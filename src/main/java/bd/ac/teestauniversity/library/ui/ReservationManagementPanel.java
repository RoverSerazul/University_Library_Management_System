package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.BookDao;
import bd.ac.teestauniversity.library.dao.ReservationDao;
import bd.ac.teestauniversity.library.dao.ReservationDaoImpl;
import bd.ac.teestauniversity.library.dao.BookDaoImpl;
import bd.ac.teestauniversity.library.model.Reservation;
import bd.ac.teestauniversity.library.util.DataSourceFactory;
import bd.ac.teestauniversity.library.service.ReservationNotificationService;

import javax.sql.DataSource;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReservationManagementPanel extends JPanel {

    private final ReservationDao reservationDao;
    private final ReservationNotificationService notifySvc;
    private final BookDao bookDao;

    private final JTextField bookIdField;
    private final JButton loadBtn;
    private final JTable table;
    private final DefaultTableModel tableModel;
    private final JButton notifyBtn;
    private final JButton cancelBtn;

    public ReservationManagementPanel() {
        DataSource ds = DataSourceFactory.getDataSource();
        this.reservationDao = new ReservationDaoImpl(ds);
        this.notifySvc = new ReservationNotificationService(ds);
        this.bookDao = new BookDaoImpl(ds);

        setLayout(new BorderLayout(8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setBorder(BorderFactory.createEmptyBorder(8,8,0,8));

        top.add(new JLabel("Book ID:"));
        bookIdField = new JTextField(8);
        top.add(bookIdField);

        loadBtn = new JButton("Load Reservations");
        top.add(loadBtn);

        notifyBtn = new JButton("Notify First");
        notifyBtn.setEnabled(false);
        top.add(notifyBtn);

        cancelBtn = new JButton("Cancel Selected");
        cancelBtn.setEnabled(false);
        top.add(cancelBtn);

        add(top, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{"Res ID","Member ID","Status","Requested At","Notified At","Expires At"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // actions
        loadBtn.addActionListener(e -> loadReservations());
        notifyBtn.addActionListener(e -> notifyFirst());
        cancelBtn.addActionListener(e -> cancelSelected());

        // enable/disable based on selection
        table.getSelectionModel().addListSelectionListener(e -> {
            boolean sel = table.getSelectedRowCount() > 0;
            cancelBtn.setEnabled(sel);
        });
    }

    private void loadReservations() {
        tableModel.setRowCount(0);
        String val = bookIdField.getText().trim();
        if (val.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a Book ID to load reservations.");
            return;
        }
        int bookId;
        try { bookId = Integer.parseInt(val); } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Book ID must be a number.");
            return;
        }

        // optional: verify book exists
        if (bookDao.findById(bookId).isEmpty()) {
            JOptionPane.showMessageDialog(this, "Book ID not found: " + bookId);
            return;
        }

        List<Reservation> list = reservationDao.findByBook(bookId);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        for (Reservation r : list) {
            tableModel.addRow(new Object[]{
                    r.getReservationId(),
                    r.getMemberId(),
                    r.getStatus(),
                    r.getRequestedAt() == null ? "" : r.getRequestedAt().format(f),
                    r.getNotifiedAt() == null ? "" : r.getNotifiedAt().format(f),
                    r.getExpiresAt() == null ? "" : r.getExpiresAt().format(f)
            });
        }

        notifyBtn.setEnabled(!list.isEmpty());
        cancelBtn.setEnabled(false);
    }

    private void notifyFirst() {
        String val = bookIdField.getText().trim();
        if (val.isEmpty()) return;
        int bookId = Integer.parseInt(val);

        // run background to avoid UI freeze
        new Thread(() -> {
            boolean ok = notifySvc.notifyNextWaiting(bookId);
            SwingUtilities.invokeLater(() -> {
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Notified first waiting member (if any).");
                    loadReservations();
                } else {
                    JOptionPane.showMessageDialog(this, "No waiting reservation to notify.");
                }
            });
        }, "notify-first").start();
    }

    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int reservationId = (int) tableModel.getValueAt(row, 0);

        int confirm = JOptionPane.showConfirmDialog(this, "Cancel reservation #" + reservationId + " ?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        boolean ok = reservationDao.updateStatus(reservationId, "CANCELLED", null, null);
        if (ok) {
            JOptionPane.showMessageDialog(this, "Cancelled.");
            loadReservations();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to cancel reservation.");
        }
    }
}
