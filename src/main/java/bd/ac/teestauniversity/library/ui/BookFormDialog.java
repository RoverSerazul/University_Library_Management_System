package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.BookDao;
import bd.ac.teestauniversity.library.model.Book;

import javax.swing.*;
import java.awt.*;

public class BookFormDialog extends JDialog {

    private final BookDao bookDao;
    private final Book book; // if null => create

    private JTextField titleField, authorField, priceField, isbnField, categoryField;
    private boolean saved = false;

    public BookFormDialog(Window owner, Book book, BookDao bookDao) {
        super(owner, (book == null ? "Add Book" : "Edit Book"), ModalityType.APPLICATION_MODAL);
        this.book = book;
        this.bookDao = bookDao;
        init();
        setSize(480, 300);
        setLocationRelativeTo(owner);
    }

    private void init() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6,6,6,6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        p.add(new JLabel("Title:"), gbc);
        gbc.gridx = 1;
        titleField = new JTextField(28);
        p.add(titleField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        p.add(new JLabel("Author:"), gbc);
        gbc.gridx = 1;
        authorField = new JTextField(28);
        p.add(authorField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        p.add(new JLabel("ISBN:"), gbc);
        gbc.gridx = 1;
        isbnField = new JTextField(28);
        p.add(isbnField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        p.add(new JLabel("Category:"), gbc);
        gbc.gridx = 1;
        categoryField = new JTextField(28);
        p.add(categoryField, gbc);

        gbc.gridx = 0; gbc.gridy = 4;
        p.add(new JLabel("Price:"), gbc);
        gbc.gridx = 1;
        priceField = new JTextField(10);
        p.add(priceField, gbc);

        gbc.gridx = 1; gbc.gridy = 5;
        gbc.anchor = GridBagConstraints.EAST;
        JButton save = new JButton("Save");
        p.add(save, gbc);

        setContentPane(p);

        // populate if editing existing
        if (book != null) {
            titleField.setText(book.getTitle());
            authorField.setText(book.getAuthor());
            isbnField.setText(book.getIsbn());
            categoryField.setText(book.getCategory());
            priceField.setText(String.valueOf(book.getPrice()));
        }

        save.addActionListener(ev -> doSave());
    }

    private void doSave() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title required");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceField.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid price");
            return;
        }

        if (book == null) {
            // CREATE new book
            Book b = new Book();
            b.setTitle(title);
            b.setAuthor(authorField.getText().trim());
            b.setIsbn(isbnField.getText().trim());
            b.setCategory(categoryField.getText().trim());
            b.setPublisher("");
            b.setPrice(price);
            b.setTotalCopies(0);

            int newId = bookDao.create(b);
            if (newId > 0) {
                saved = true;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save book");
            }

        } else {
            // UPDATE existing book
            book.setTitle(title);
            book.setAuthor(authorField.getText().trim());
            book.setIsbn(isbnField.getText().trim());
            book.setCategory(categoryField.getText().trim());
            book.setPrice(price);

            // keep publisher empty for now
            book.setPublisher("");

            boolean ok = bookDao.update(book);
            if (ok) {
                saved = true;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update book");
            }
        }
    }

    public boolean isSaved() { return saved; }
}
