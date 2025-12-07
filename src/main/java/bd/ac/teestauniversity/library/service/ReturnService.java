package bd.ac.teestauniversity.library.service;

import bd.ac.teestauniversity.library.dao.*;
import bd.ac.teestauniversity.library.model.FineRecord;
import bd.ac.teestauniversity.library.model.Loan;
import bd.ac.teestauniversity.library.model.BorrowLimit;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

public class ReturnService {

    private final DataSource ds;
    private final LoanDao loanDao;
    private final BookCopyDao copyDao;
    private final FineDao fineDao;
    private final BorrowLimitDao borrowLimitDao;

    // fallback fine per day if borrow_limits row missing
    private static final double DEFAULT_FINE_PER_DAY = 20.00;

    public ReturnService(DataSource ds) {
        this.ds = ds;
        this.loanDao = new LoanDaoImpl(ds);
        this.copyDao = new BookCopyDaoImpl(ds);
        this.fineDao = new FineDaoImpl(ds);
        this.borrowLimitDao = new BorrowLimitDaoImpl(ds);
    }

    /**
     * Process return by loan id.
     *
     * @param loanId     loan id to return
     * @param processedBy user_id of librarian handling the return (nullable)
     * @return a Result object with info: fineAmount (0 if none), fineId (null if none)
     * @throws BorrowException on validation or DB error
     */
    public ReturnResult returnLoan(int loanId, Integer processedBy) {
        try (Connection c = ds.getConnection()) {
            try {
                c.setAutoCommit(false);

                Optional<Loan> maybeLoan = loanDao.findById(loanId);
                if (maybeLoan.isEmpty()) throw new BorrowException("Loan not found: " + loanId);
                Loan loan = maybeLoan.get();

                if (!"ISSUED".equalsIgnoreCase(loan.getStatus()) && !"OVERDUE".equalsIgnoreCase(loan.getStatus())) {
                    // If it is already returned, we refuse (or could allow idempotent)
                    throw new BorrowException("Loan is not currently issued/overdue. Status=" + loan.getStatus());
                }

                LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());
                LocalDateTime dueAt = loan.getDueAt();
                double fineAmount = 0.0;
                Integer createdFineId = null;

                // Determine member_type to fetch fine rate
                String memberType = null;
                try (PreparedStatement ps = c.prepareStatement("SELECT member_type FROM members WHERE member_id = ?")) {
                    ps.setInt(1, loan.getMemberId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) memberType = rs.getString("member_type");
                    }
                }

                double finePerDay = DEFAULT_FINE_PER_DAY;
                if (memberType != null) {
                    var maybeLimit = borrowLimitDao.findByMemberType(memberType);
                    if (maybeLimit.isPresent()) finePerDay = maybeLimit.get().getFinePerDay();
                }

                // calculate overdue days (if any)
                if (dueAt != null && now.isAfter(dueAt)) {
                    Duration dur = Duration.between(dueAt, now);
                    long days = dur.toDays();
                    // if there is remainder hours, treat as full day (i.e., ceil)
                    if (dur.minusDays(days).toMillis() > 0) days += 1;
                    if (days < 0) days = 0;
                    fineAmount = days * finePerDay;
                }

                // 1) update loan: returned_at, status, fine_accrued
                boolean updatedLoan = loanDao.markReturned(loanId, "RETURNED", fineAmount);
                if (!updatedLoan) throw new BorrowException("Failed to update loan return status");

                // 2) update copy to AVAILABLE
                boolean updatedCopy = copyDao.updateStatus(loan.getCopyId(), "AVAILABLE");
                if (!updatedCopy) throw new BorrowException("Failed to mark copy as AVAILABLE");

                // 3) if fine > 0 -> create fine record
                if (fineAmount > 0.0) {
                    FineRecord fr = new FineRecord();
                    fr.setLoanId(loanId);
                    fr.setMemberId(loan.getMemberId());
                    fr.setAmount(fineAmount);
                    fr.setCreatedAt(LocalDateTime.now(ZoneId.systemDefault()));
                    fr.setStatus("UNPAID");
                    fr.setNote("Auto-calculated overdue fine: " + finePerDay + " per day");
                    int fineId = fineDao.create(fr);
                    createdFineId = fineId;
                }

                c.commit();
                return new ReturnResult(fineAmount, createdFineId);
            } catch (Exception ex) {
                try { c.rollback(); } catch (Exception ignored) {}
                if (ex instanceof BorrowException) throw (BorrowException) ex;
                throw new BorrowException("Error processing return: " + ex.getMessage(), ex);
            } finally {
                try { c.setAutoCommit(true); } catch (Exception ignored) {}
            }
        } catch (BorrowException be) {
            throw be;
        } catch (Exception e) {
            throw new BorrowException("DB error processing return", e);
        }
    }

    /** Simple result container. */
    public static class ReturnResult {
        public final double fineAmount;
        public final Integer fineId; // null when none

        public ReturnResult(double fineAmount, Integer fineId) {
            this.fineAmount = fineAmount;
            this.fineId = fineId;
        }
    }
}
