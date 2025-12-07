package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.BookCopyDao;
import bd.ac.teestauniversity.library.dao.BookCopyDaoImpl;
import bd.ac.teestauniversity.library.dao.MemberDao;
import bd.ac.teestauniversity.library.dao.MemberDaoImpl;
import bd.ac.teestauniversity.library.model.BookCopy;
import bd.ac.teestauniversity.library.model.Member;
import bd.ac.teestauniversity.library.service.BorrowException;
import bd.ac.teestauniversity.library.service.BorrowService;
import bd.ac.teestauniversity.library.util.DataSourceFactory;

import javax.sql.DataSource;
import javax.swing.*;
import java.awt.*;
import java.util.Optional;

public class BorrowPanel extends JPanel {

    private final BookCopyDao copyDao;
    private final MemberDao memberDao;
    private final BorrowService borrowService;

    private final JTextField copyIdField;
    private final JTextField memberIdField;
    private final JButton lookupCopyBtn;
    private final JLabel copyInfoLabel;
    private final JButton issueBtn;

    public BorrowPanel() {
        DataSource ds = DataSourceFactory.getDataSource();
        this.copyDao = new BookCopyDaoImpl(ds);
        this.memberDao = new MemberDaoImpl(ds);
        this.borrowService = new BorrowService(ds);

        setLayout(new BorderLayout(8,8));
        JPanel top = new JPanel(new GridBagLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8,8,0,8));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4,4,4,4);
        g.gridx = 0; g.gridy = 0; g.anchor = GridBagConstraints.WEST;
        top.add(new JLabel("Copy ID:"), g);
        g.gridx = 1;
        copyIdField = new JTextField(8);
        top.add(copyIdField, g);

        g.gridx = 2;
        lookupCopyBtn = new JButton("Lookup Copy");
        top.add(lookupCopyBtn, g);

        g.gridx = 0; g.gridy = 1;
        top.add(new JLabel("Member ID:"), g);
        g.gridx = 1;
        memberIdField = new JTextField(8);
        top.add(memberIdField, g);

        g.gridx = 0; g.gridy = 2; g.gridwidth = 3;
        copyInfoLabel = new JLabel("No copy loaded.");
        copyInfoLabel.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        top.add(copyInfoLabel, g);

        g.gridy = 3;
        issueBtn = new JButton("Issue to Member");
        issueBtn.setEnabled(false);
        top.add(issueBtn, g);

        add(top, BorderLayout.NORTH);

        // actions
        lookupCopyBtn.addActionListener(e -> lookupCopy());
        issueBtn.addActionListener(e -> issueCopy());
    }

    private void lookupCopy() {
        copyInfoLabel.setText("Looking up...");
        String s = copyIdField.getText().trim();
        if (s.isEmpty()) { copyInfoLabel.setText("Enter copy id."); issueBtn.setEnabled(false); return; }
        int copyId;
        try { copyId = Integer.parseInt(s); } catch (NumberFormatException ex) { copyInfoLabel.setText("Copy id must be numeric."); issueBtn.setEnabled(false); return; }

        Optional<BookCopy> oc = copyDao.findById(copyId);
        if (oc.isEmpty()) { copyInfoLabel.setText("Copy not found: " + copyId); issueBtn.setEnabled(false); return; }
        BookCopy c = oc.get();
        copyInfoLabel.setText("<html>Copy #" + c.getCopyId() + " — BookId: " + c.getBookId() +
                " — Status: <b>" + c.getStatus() + "</b> — Barcode: " + (c.getBarcode()==null? "-" : c.getBarcode()) + "</html>");
        issueBtn.setEnabled("AVAILABLE".equalsIgnoreCase(c.getStatus()));
    }

    private void issueCopy() {
        String sc = copyIdField.getText().trim();
        String sm = memberIdField.getText().trim();
        if (sc.isEmpty() || sm.isEmpty()) { JOptionPane.showMessageDialog(this, "Enter both copy id and member id."); return; }
        int copyId, memberId;
        try { copyId = Integer.parseInt(sc); memberId = Integer.parseInt(sm); } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "IDs must be numeric."); return; }

        // Optional: validate member exists
        Optional<Member> om = memberDao.findById(memberId);
        if (om.isEmpty()) { JOptionPane.showMessageDialog(this, "Member not found: " + memberId); return; }

        // run in background
        issueBtn.setEnabled(false);
        new Thread(() -> {
            try {
                int loanId = borrowService.issueCopyToMember(copyId, memberId, null);
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Issued. Loan ID: " + loanId);
                    lookupCopy(); // refresh
                });
            } catch (BorrowException be) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Cannot issue: " + be.getMessage()));
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error issuing copy: " + ex.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> issueBtn.setEnabled(true));
            }
        }, "issue-copy").start();
    }
}
