package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.LoanDao;
import bd.ac.teestauniversity.library.dao.LoanDaoImpl;
import bd.ac.teestauniversity.library.model.Loan;
import bd.ac.teestauniversity.library.service.BorrowException;
import bd.ac.teestauniversity.library.service.ReturnService;
import bd.ac.teestauniversity.library.util.DataSourceFactory;

import javax.sql.DataSource;
import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class ReturnPanel extends JPanel {

    private final LoanDao loanDao;
    private final ReturnService returnService;

    private final JTextField loanIdField;
    private final JButton lookupBtn;
    private final JLabel loanInfo;
    private final JButton returnBtn;

    private Optional<Loan> currentLoan = Optional.empty();

    public ReturnPanel() {
        DataSource ds = DataSourceFactory.getDataSource();
        this.loanDao = new LoanDaoImpl(ds);
        this.returnService = new ReturnService(ds);

        setLayout(new BorderLayout(8,8));
        JPanel top = new JPanel(new GridBagLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8,8,0,8));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4,4,4,4);
        g.gridx = 0; g.gridy = 0; g.anchor = GridBagConstraints.WEST;
        top.add(new JLabel("Loan ID:"), g);
        g.gridx = 1;
        loanIdField = new JTextField(8);
        top.add(loanIdField, g);

        g.gridx = 2;
        lookupBtn = new JButton("Lookup Loan");
        top.add(lookupBtn, g);

        g.gridx = 0; g.gridy = 1; g.gridwidth = 3;
        loanInfo = new JLabel("No loan loaded.");
        loanInfo.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        top.add(loanInfo, g);

        g.gridy = 2;
        returnBtn = new JButton("Process Return");
        returnBtn.setEnabled(false);
        top.add(returnBtn, g);

        add(top, BorderLayout.NORTH);

        // actions
        lookupBtn.addActionListener(e -> lookupLoan());
        returnBtn.addActionListener(e -> processReturn());
    }

    private void lookupLoan() {
        loanInfo.setText("Looking up...");
        String s = loanIdField.getText().trim();
        if (s.isEmpty()) { loanInfo.setText("Enter loan id."); returnBtn.setEnabled(false); currentLoan = Optional.empty(); return; }
        int loanId;
        try { loanId = Integer.parseInt(s); } catch (NumberFormatException ex) { loanInfo.setText("Loan id must be numeric."); returnBtn.setEnabled(false); currentLoan = Optional.empty(); return; }

        Optional<Loan> ol = loanDao.findById(loanId);
        if (ol.isEmpty()) { loanInfo.setText("Loan not found: " + loanId); returnBtn.setEnabled(false); currentLoan = Optional.empty(); return; }

        Loan loan = ol.get();
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        String info = "<html>Loan #" + loan.getLoanId() +
                " — Copy: " + loan.getCopyId() +
                " — Member: " + loan.getMemberId() +
                " — Issued: " + (loan.getIssuedAt()==null ? "-" : loan.getIssuedAt().format(f)) +
                " — Due: " + (loan.getDueAt()==null ? "-" : loan.getDueAt().format(f)) +
                " — Status: <b>" + loan.getStatus() + "</b></html>";
        loanInfo.setText(info);
        currentLoan = Optional.of(loan);
        returnBtn.setEnabled("ISSUED".equalsIgnoreCase(loan.getStatus()) || "OVERDUE".equalsIgnoreCase(loan.getStatus()));
    }

    private void processReturn() {
        if (currentLoan.isEmpty()) { JOptionPane.showMessageDialog(this, "No loan loaded."); return; }
        int loanId = currentLoan.get().getLoanId();

        int confirm = JOptionPane.showConfirmDialog(this, "Process return for loan #" + loanId + " ?", "Confirm return", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        // run background
        returnBtn.setEnabled(false);
        new Thread(() -> {
            try {
                ReturnService.ReturnResult res = returnService.returnLoan(loanId, null);
                SwingUtilities.invokeLater(() -> {
                    String msg;
                    if (res.fineAmount > 0.0) {
                        msg = String.format("Return processed. Fine: %.2f (fine id: %s)", res.fineAmount, res.fineId==null ? "n/a" : res.fineId.toString());
                    } else {
                        msg = "Return processed. No fine.";
                    }
                    JOptionPane.showMessageDialog(this, msg);
                    lookupLoan(); // refresh status
                });
            } catch (BorrowException be) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Cannot process return: " + be.getMessage()));
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error processing return: " + ex.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> returnBtn.setEnabled(true));
            }
        }, "process-return").start();
    }
}
