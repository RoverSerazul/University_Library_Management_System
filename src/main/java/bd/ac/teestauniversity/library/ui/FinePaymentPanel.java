package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.FineDao;
import bd.ac.teestauniversity.library.dao.FineDaoImpl;
import bd.ac.teestauniversity.library.dao.MemberDao;
import bd.ac.teestauniversity.library.dao.MemberDaoImpl;
import bd.ac.teestauniversity.library.model.FineRecord;
import bd.ac.teestauniversity.library.util.DataSourceFactory;

import javax.sql.DataSource;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Optional;

public class FinePaymentPanel extends JPanel {

    private final FineDao fineDao;
    private final MemberDao memberDao;

    private final JTextField memberIdField;
    private final JButton loadBtn;
    private final JTable table;
    private final DefaultTableModel tableModel;
    private final JButton payBtn;

    public FinePaymentPanel() {
        DataSource ds = DataSourceFactory.getDataSource();
        this.fineDao = new FineDaoImpl(ds);
        this.memberDao = new MemberDaoImpl(ds);

        setLayout(new BorderLayout(8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setBorder(BorderFactory.createEmptyBorder(8,8,0,8));

        top.add(new JLabel("Member ID:"));
        memberIdField = new JTextField(8);
        top.add(memberIdField);

        loadBtn = new JButton("Load Unpaid Fines");
        top.add(loadBtn);

        payBtn = new JButton("Mark Paid");
        payBtn.setEnabled(false);
        top.add(payBtn);

        add(top, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{"Fine ID","Loan ID","Amount","Created At","Status","Note"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // actions
        loadBtn.addActionListener(e -> loadFines());
        payBtn.addActionListener(e -> markSelectedPaid());

        table.getSelectionModel().addListSelectionListener(e -> {
            payBtn.setEnabled(table.getSelectedRowCount() > 0);
        });
    }

    private void loadFines() {
        tableModel.setRowCount(0);
        String s = memberIdField.getText().trim();
        if (s.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter member id."); return; }
        int memberId;
        try { memberId = Integer.parseInt(s); } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Member id must be numeric."); return; }

        Optional<?> m = memberDao.findById(memberId);
        if (m.isEmpty()) { JOptionPane.showMessageDialog(this, "Member not found: " + memberId); return; }

        List<FineRecord> fines = fineDao.findUnpaidByMember(memberId);
        for (FineRecord f : fines) {
            tableModel.addRow(new Object[]{
                    f.getFineId(),
                    f.getLoanId() == null ? "" : f.getLoanId(),
                    String.format("%.2f", f.getAmount()),
                    f.getCreatedAt(),
                    f.getStatus(),
                    f.getNote()
            });
        }
    }

    private void markSelectedPaid() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int fineId = (int) tableModel.getValueAt(row, 0);

        String cashier = JOptionPane.showInputDialog(this, "Enter cashier name / payment reference:", "Cashier", JOptionPane.PLAIN_MESSAGE);
        if (cashier == null) return; // cancelled

        boolean ok = fineDao.markPaid(fineId, cashier == null ? "cash" : cashier);
        if (ok) {
            JOptionPane.showMessageDialog(this, "Fine marked as PAID.");
            loadFines();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to mark fine paid.");
        }
    }
}
