package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.BookCopyDao;
import bd.ac.teestauniversity.library.model.Book;
import bd.ac.teestauniversity.library.model.BookCopy;
import bd.ac.teestauniversity.library.util.BarcodeUtil;
import bd.ac.teestauniversity.library.util.PdfLabelPrinter;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.List;

public class CopyManagementDialog extends JDialog {

    private final Book book;
    private final BookCopyDao copyDao;
    private final JButton deleteCopyBtn;

    private DefaultTableModel model;
    private JTable table;
    private JPanel controlsPanel;
    private JButton printBarcodeBtn;
    private final Runnable onChange;

    public CopyManagementDialog(Window owner, Book book, BookCopyDao copyDao, Runnable onChange) {
        super(owner, "Manage Copies - " + book.getTitle(), ModalityType.APPLICATION_MODAL);
        this.book = book;
        this.copyDao = copyDao;
        this.onChange = onChange;
        deleteCopyBtn = new JButton("Delete Copy");
        deleteCopyBtn.setEnabled(false);
        init();
        loadCopies();
        setSize(700, 420);
        setLocationRelativeTo(owner);
    }


    private void init() {
        setLayout(new BorderLayout(8,8));

        model = new DefaultTableModel(new Object[]{"CopyId","Barcode","Acquired","Status"}, 0) {
            @Override public boolean isCellEditable(int r,int c){ return false; }
        };

        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // controls
        controlsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addCopy = new JButton("Add Copy");
        printBarcodeBtn = new JButton("Print Selected Barcode (PDF)");
        printBarcodeBtn.setEnabled(false);
        controlsPanel.add(addCopy);
        controlsPanel.add(printBarcodeBtn);
        controlsPanel.add(deleteCopyBtn);

        add(controlsPanel, BorderLayout.NORTH);

        // listeners
        addCopy.addActionListener(e -> doAddCopy());
        printBarcodeBtn.addActionListener(e -> doPrintBarcode());

        // delete action
        deleteCopyBtn.addActionListener(ev -> {
            int r = table.getSelectedRow();
            if (r < 0) {
                JOptionPane.showMessageDialog(this, "Select a copy to delete.");
                return;
            }
            int copyId = (int) model.getValueAt(r, 0);
            String barcode = String.valueOf(model.getValueAt(r, 1));
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Delete copy ID " + copyId + " (barcode: " + barcode + ")?\nThis cannot be undone.",
                    "Confirm delete copy",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (onChange != null) onChange.run();
            if (confirm != JOptionPane.YES_OPTION) return;

            try {
                boolean ok = copyDao.deleteById(copyId);
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Copy deleted.");
                    loadCopies();
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Delete failed. Copy may be currently issued (active loan).",
                            "Cannot delete",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Error deleting copy: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // enable/disable buttons based on table selection
        table.getSelectionModel().addListSelectionListener((ListSelectionEvent e) -> {
            boolean sel = table.getSelectedRow() >= 0;
            deleteCopyBtn.setEnabled(sel);
            printBarcodeBtn.setEnabled(sel);
        });
    }

    private void loadCopies() {
        model.setRowCount(0);
        List<BookCopy> copies = copyDao.findByBookId(book.getBookId());
        for (BookCopy c : copies) {
            model.addRow(new Object[]{c.getCopyId(), c.getBarcode(), c.getAcquisitionDate(), c.getStatus()});
        }
    }

    private void doAddCopy() {
        String base = "BC" + String.format("%05d", book.getBookId());
        // generate unique barcode suffix (timestamp)
        String barcode = base + "-" + System.currentTimeMillis();
        BookCopy bc = new BookCopy();
        bc.setBookId(book.getBookId());
        bc.setBarcode(barcode);
        bc.setAcquisitionDate(LocalDate.now());
        bc.setStatus("AVAILABLE");
        int newId = copyDao.create(bc);
        if (onChange != null) onChange.run();
        if (newId > 0) {
            JOptionPane.showMessageDialog(this, "Copy added with barcode: " + barcode);
            loadCopies();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to add copy");
        }
    }

    private void doPrintBarcode() {
        int r = table.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Select a copy"); return; }
        String barcode = String.valueOf(model.getValueAt(r, 1));
        BufferedImage img = BarcodeUtil.generateCode128(barcode, 400, 100);

        // create PDF file in user home
        String out = System.getProperty("user.home") + "/barcode_" + barcode + ".pdf";
        PdfLabelPrinter.printLabels(out, new BufferedImage[]{img});
        JOptionPane.showMessageDialog(this, "PDF saved: " + out);
    }
}
