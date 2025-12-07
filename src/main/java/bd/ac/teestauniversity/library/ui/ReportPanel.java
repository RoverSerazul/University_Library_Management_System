package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.service.ReportService;
import bd.ac.teestauniversity.library.util.DataSourceFactory;

import javax.sql.DataSource;
import javax.swing.*;
import java.awt.*;
import java.io.File;

public class ReportPanel extends JPanel {

    private final ReportService reportService;
    private final JButton invBtn;
    private final JButton loansBtn;
    private final JButton finesBtn;

    public ReportPanel() {
        DataSource ds = DataSourceFactory.getDataSource();
        this.reportService = new ReportService(ds);

        setLayout(new FlowLayout(FlowLayout.LEFT, 12, 12));
        invBtn = new JButton("Export Inventory CSV");
        loansBtn = new JButton("Export Active Loans CSV");
        finesBtn = new JButton("Export Unpaid Fines CSV");

        add(invBtn);
        add(loansBtn);
        add(finesBtn);

        invBtn.addActionListener(e -> exportInventory());
        loansBtn.addActionListener(e -> exportLoans());
        finesBtn.addActionListener(e -> exportFines());
    }

    private void exportInventory() {
        invBtn.setEnabled(false);
        new Thread(() -> {
            try {
                File f = reportService.exportInventoryCsv();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Inventory exported to: " + f.getAbsolutePath()));
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> invBtn.setEnabled(true));
            }
        }, "export-inv").start();
    }

    private void exportLoans() {
        loansBtn.setEnabled(false);
        new Thread(() -> {
            try {
                File f = reportService.exportActiveLoansCsv();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Active loans exported to: " + f.getAbsolutePath()));
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> loansBtn.setEnabled(true));
            }
        }, "export-loans").start();
    }

    private void exportFines() {
        finesBtn.setEnabled(false);
        new Thread(() -> {
            try {
                File f = reportService.exportUnpaidFinesCsv();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Unpaid fines exported to: " + f.getAbsolutePath()));
            } catch (Exception ex) {
                ex.printStackTrace();
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> finesBtn.setEnabled(true));
            }
        }, "export-fines").start();
    }
}
