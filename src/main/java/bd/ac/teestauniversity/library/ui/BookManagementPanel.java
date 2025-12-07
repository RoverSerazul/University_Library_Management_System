package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.BookDao;
import bd.ac.teestauniversity.library.dao.BookCopyDao;
import bd.ac.teestauniversity.library.dao.BookCopyDaoImpl;
import bd.ac.teestauniversity.library.model.Book;
import bd.ac.teestauniversity.library.model.BookCopy;
import bd.ac.teestauniversity.library.util.DataSourceFactory;
import bd.ac.teestauniversity.library.util.BarcodeUtil;
import bd.ac.teestauniversity.library.util.PdfLabelPrinter;

import javax.sql.DataSource;
import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Enhanced BookManagementPanel with search and simple filters.
 * Constructor now receives BookDao instance.
 */
public class BookManagementPanel extends JPanel {

    private final BookDao bookDao;
    private final BookCopyDao copyDao;
    private final JButton deleteBtn;
    private JTable table;
    private DefaultTableModel model;

    private JTextField searchField;
    private JComboBox<String> filterCombo;

    public BookManagementPanel(BookDao bookDao) {
        this.bookDao = bookDao;
        DataSource ds = DataSourceFactory.getDataSource();
        this.copyDao = new BookCopyDaoImpl(ds);
        // create deleteBtn early so it can be referenced in init()
        deleteBtn = new JButton("Delete");
        deleteBtn.setEnabled(false);
        init();
        loadBooks();
    }

    private void init() {
        setLayout(new BorderLayout(8,8));
        model = new DefaultTableModel(new Object[]{"ID","Title","Author","Category","Price","Copies"}, 0) {
            @Override public boolean isCellEditable(int row,int col){ return false; }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(8,8));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addBtn = new JButton("Add Book");
        JButton editBtn = new JButton("Edit Book");
        JButton manageCopies = new JButton("Manage Copies");
        controls.add(addBtn);
        controls.add(editBtn);
        controls.add(manageCopies);

        // add delete button to controls
        controls.add(deleteBtn);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        searchField = new JTextField(20);
        filterCombo = new JComboBox<>(new String[]{"All","Title","Author","Category"});
        JButton searchBtn = new JButton("Search");
        JButton clearBtn = new JButton("Clear");
        searchPanel.add(filterCombo);
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(clearBtn);

        top.add(controls, BorderLayout.WEST);
        top.add(searchPanel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        addBtn.addActionListener(e -> doAdd());
        editBtn.addActionListener(e -> doEdit());
        manageCopies.addActionListener(e -> doManageCopies());
        searchBtn.addActionListener(e -> doSearch());
        clearBtn.addActionListener(e -> {
            searchField.setText("");
            loadBooks();
        });

        // selection listener to enable delete/edit/manage buttons
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override public void valueChanged(ListSelectionEvent e) {
                boolean sel = table.getSelectedRow() >= 0;
                deleteBtn.setEnabled(sel);
            }
        });

        // delete action
        deleteBtn.addActionListener(ev -> {
            int r = table.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Select a book to delete.");
                return;
            }
            int bookId = (int) model.getValueAt(r, 0);
            String title = String.valueOf(model.getValueAt(r, 1));

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Delete book \"" + title + "\" (ID: " + bookId + ")?\nThis will fail if copies exist.",
                    "Confirm delete",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) return;

            try {
                boolean ok = bookDao.delete(bookId);
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Book deleted.");
                    loadBooks();
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Delete failed. Book may have existing copies. Remove copies first, or use force-delete (admin).",
                            "Delete failed",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error deleting book: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    public void loadBooks() {
        model.setRowCount(0);
        List<Book> books = bookDao.findAll(1000, 0);
        for (Book b : books) {
            model.addRow(new Object[]{
                    b.getBookId(),
                    b.getTitle(),
                    b.getAuthor(),
                    b.getCategory(),
                    b.getPrice(),
                    b.getTotalCopies()
            });
        }
    }

    private void doSearch() {
        String q = searchField.getText().trim().toLowerCase();
        String mode = (String) filterCombo.getSelectedItem();
        List<Book> books = bookDao.findAll(1000, 0);
        List<Book> filtered = books.stream().filter(b -> {
            if (q.isEmpty()) return true;
            switch (mode) {
                case "Title": return b.getTitle() != null && b.getTitle().toLowerCase().contains(q);
                case "Author": return b.getAuthor() != null && b.getAuthor().toLowerCase().contains(q);
                case "Category": return b.getCategory() != null && b.getCategory().toLowerCase().contains(q);
                default: // All
                    return (b.getTitle()!=null && b.getTitle().toLowerCase().contains(q))
                            || (b.getAuthor()!=null && b.getAuthor().toLowerCase().contains(q))
                            || (b.getCategory()!=null && b.getCategory().toLowerCase().contains(q));
            }
        }).collect(Collectors.toList());

        model.setRowCount(0);
        for (Book b : filtered) {
            model.addRow(new Object[]{b.getBookId(), b.getTitle(), b.getAuthor(), b.getCategory(), b.getPrice(), b.getTotalCopies()});
        }
    }

    private void doAdd() {
        BookFormDialog dlg = new BookFormDialog(SwingUtilities.getWindowAncestor(this), null, bookDao);
        dlg.setVisible(true);
        if (dlg.isSaved()) loadBooks();
    }

    private void doEdit() {
        int r = table.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Select a book"); return; }
        int id = (int) model.getValueAt(r, 0);
        Book b = bookDao.findById(id).orElse(null);
        if (b == null) return;
        BookFormDialog dlg = new BookFormDialog(SwingUtilities.getWindowAncestor(this), b, bookDao);
        dlg.setVisible(true);
        if (dlg.isSaved()) loadBooks();
    }

    private void doManageCopies() {
        int r = table.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Select a book"); return; }
        int id = (int) model.getValueAt(r, 0);
        Book b = bookDao.findById(id).orElse(null);
        if (b == null) return;
        CopyManagementDialog dlg = new CopyManagementDialog(
                SwingUtilities.getWindowAncestor(this),
                b,
                copyDao,
                () -> SwingUtilities.invokeLater(() -> loadBooks()) // safe UI thread call
        );
        dlg.setVisible(true);
// no additional loadBooks() needed here — dialog will trigger callback on changes
    }
}
