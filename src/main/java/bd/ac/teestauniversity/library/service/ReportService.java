package bd.ac.teestauniversity.library.service;

import bd.ac.teestauniversity.library.dao.BookDao;
import bd.ac.teestauniversity.library.dao.BookDaoImpl;
import bd.ac.teestauniversity.library.dao.LoanDao;
import bd.ac.teestauniversity.library.dao.LoanDaoImpl;
import bd.ac.teestauniversity.library.dao.FineDao;
import bd.ac.teestauniversity.library.dao.FineDaoImpl;
import bd.ac.teestauniversity.library.model.Book;
import bd.ac.teestauniversity.library.model.Loan;
import bd.ac.teestauniversity.library.model.FineRecord;
import bd.ac.teestauniversity.library.util.DataSourceFactory;
import bd.ac.teestauniversity.library.util.CsvUtil;

import javax.sql.DataSource;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportService {

    private final DataSource ds;
    private final BookDao bookDao;
    private final LoanDao loanDao;
    private final FineDao fineDao;

    public ReportService(DataSource ds) {
        this.ds = ds;
        this.bookDao = new BookDaoImpl(ds);
        this.loanDao = new LoanDaoImpl(ds);
        this.fineDao = new FineDaoImpl(ds);
    }

    /** Inventory CSV: book_id,title,author,category,price,total_copies */
    public File exportInventoryCsv() throws IOException {
        List<Book> books = bookDao.findAll(10000, 0);
        List<String[]> rows = new ArrayList<>();
        for (Book b : books) {
            rows.add(new String[]{
                    String.valueOf(b.getBookId()),
                    b.getTitle(),
                    b.getAuthor(),
                    b.getCategory(),
                    String.format("%.2f", b.getPrice()),
                    String.valueOf(b.getTotalCopies())
            });
        }
        String[] header = {"Book ID","Title","Author","Category","Price","Total Copies"};
        return CsvUtil.writeCsv("inventory_report", header, rows);
    }

    /** Active loans CSV: loan_id,copy_id,book_id,member_id,issued_at,due_at,status */
    public File exportActiveLoansCsv() throws IOException {
        // We rely on loanDao.findActiveByMember per-member; for global active loans we use findAll-like approach if available.
        // If LoanDaoImpl lacks global findAll, we can query loans table directly here (simple).
        var rows = new ArrayList<String[]>();
        try (var c = ds.getConnection();
             var ps = c.prepareStatement("SELECT loan_id, copy_id, member_id, issued_at, due_at, status FROM loans WHERE status IN ('ISSUED','OVERDUE')")) {
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            String.valueOf(rs.getInt("loan_id")),
                            String.valueOf(rs.getInt("copy_id")),
                            "", // book_id unknown here without join; we can leave blank or join if needed
                            String.valueOf(rs.getInt("member_id")),
                            String.valueOf(rs.getTimestamp("issued_at")),
                            String.valueOf(rs.getTimestamp("due_at")),
                            rs.getString("status")
                    });
                }
            }
        } catch (Exception ex) {
            throw new IOException("DB error exporting active loans: " + ex.getMessage(), ex);
        }
        String[] header = {"Loan ID","Copy ID","Book ID","Member ID","Issued At","Due At","Status"};
        return CsvUtil.writeCsv("active_loans", header, rows);
    }

    /** Unpaid fines CSV: fine_id,loan_id,member_id,amount,created_at,status,note */
    public File exportUnpaidFinesCsv() throws IOException {
        List<FineRecord> all = new ArrayList<>();
        try (var c = ds.getConnection();
             var ps = c.prepareStatement("SELECT fine_id, loan_id, member_id, amount, created_at, status, note FROM fines WHERE status = 'UNPAID'")) {
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    FineRecord f = new FineRecord();
                    f.setFineId(rs.getInt("fine_id"));
                    int loan = rs.getInt("loan_id");
                    if (!rs.wasNull()) f.setLoanId(loan);
                    f.setMemberId(rs.getInt("member_id"));
                    f.setAmount(rs.getDouble("amount"));
                    var t = rs.getTimestamp("created_at");
                    if (t != null) f.setCreatedAt(t.toLocalDateTime());
                    f.setStatus(rs.getString("status"));
                    f.setNote(rs.getString("note"));
                    all.add(f);
                }
            }
        } catch (Exception ex) {
            throw new IOException("DB error exporting fines: " + ex.getMessage(), ex);
        }

        List<String[]> rows = new ArrayList<>();
        for (FineRecord f : all) {
            rows.add(new String[]{
                    String.valueOf(f.getFineId()),
                    f.getLoanId() == null ? "" : String.valueOf(f.getLoanId()),
                    String.valueOf(f.getMemberId()),
                    String.format("%.2f", f.getAmount()),
                    f.getCreatedAt() == null ? "" : f.getCreatedAt().toString(),
                    f.getStatus(),
                    f.getNote() == null ? "" : f.getNote()
            });
        }
        String[] header = {"Fine ID","Loan ID","Member ID","Amount","Created At","Status","Note"};
        return CsvUtil.writeCsv("unpaid_fines", header, rows);
    }
}
