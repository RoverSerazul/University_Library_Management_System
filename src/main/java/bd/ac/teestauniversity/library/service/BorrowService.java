package bd.ac.teestauniversity.library.service;

import bd.ac.teestauniversity.library.dao.*;
import bd.ac.teestauniversity.library.model.BorrowLimit;
import bd.ac.teestauniversity.library.model.Loan;
import bd.ac.teestauniversity.library.model.Reservation;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

public class BorrowService {

    private final DataSource ds;
    private final BookCopyDao copyDao;
    private final LoanDao loanDao;
    private final ReservationDao reservationDao;
    private final BorrowLimitDao borrowLimitDao;

    public BorrowService(DataSource ds) {
        this.ds = ds;
        this.copyDao = new BookCopyDaoImpl(ds);
        this.loanDao = new LoanDaoImpl(ds);
        this.reservationDao = new ReservationDaoImpl(ds);
        this.borrowLimitDao = new BorrowLimitDaoImpl(ds);
    }

    /**
     * Issue a specific copy to a member.
     *
     * @param copyId    id of the book copy
     * @param memberId  id of the member
     * @param createdBy user_id of librarian/admin performing the action (nullable)
     * @return generated loan id
     * @throws BorrowException on any validation error
     */
    public int issueCopyToMember(int copyId, int memberId, Integer createdBy) {
        try (Connection c = ds.getConnection()) {
            try {
                c.setAutoCommit(false);

                // 1) check copy exists and available
                Optional<bd.ac.teestauniversity.library.model.BookCopy> maybeCopy = copyDao.findById(copyId);
                if (maybeCopy.isEmpty()) throw new BorrowException("Copy not found: " + copyId);
                bd.ac.teestauniversity.library.model.BookCopy copy = maybeCopy.get();
                if (!"AVAILABLE".equalsIgnoreCase(copy.getStatus())) {
                    throw new BorrowException("Copy not available (status=" + copy.getStatus() + ")");
                }

                // ensure bookId is available
                int bookId = copy.getBookId();

                // 2) get member_type
                String memberType = null;
                try (PreparedStatement ps = c.prepareStatement("SELECT member_type FROM members WHERE member_id = ?")) {
                    ps.setInt(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            memberType = rs.getString("member_type");
                        }
                    }
                }
                if (memberType == null) throw new BorrowException("Member not found: " + memberId);

                // 3) get borrow limits for this member type
                String finalMemberType = memberType;
                BorrowLimit limit = borrowLimitDao.findByMemberType(memberType)
                        .orElseThrow(() -> new BorrowException("No borrow limit configured for member type: " + finalMemberType));

                // 4) check active loans count
                int active = loanDao.countActiveLoansByMember(memberId);
                if (active >= limit.getMaxBooks()) {
                    throw new BorrowException("Member has reached max borrowed books (" + limit.getMaxBooks() + ")");
                }

                // 5) check reservation queue for the book (no lambdas)
                int waitingCount = reservationDao.countWaitingByBook(bookId);
                boolean memberIsFirstInQueue = true;
                if (waitingCount > 0) {
                    List<Reservation> allReservations = reservationDao.findByBook(bookId);
                    if (allReservations != null && !allReservations.isEmpty()) {
                        Reservation first = allReservations.get(0);
                        if (first.getMemberId() != memberId) {
                            memberIsFirstInQueue = false;
                        }
                    }
                }
                if (waitingCount > 0 && !memberIsFirstInQueue) {
                    throw new BorrowException("Book has waiting list; cannot issue to this member.");
                }

                // 6) build Loan and compute due date
                LocalDateTime issuedAt = LocalDateTime.now(ZoneId.systemDefault());
                LocalDateTime dueAt = issuedAt.plusDays(limit.getMaxDays());

                Loan loan = new Loan();
                loan.setCopyId(copyId);
                loan.setMemberId(memberId);
                loan.setIssuedAt(issuedAt);
                loan.setDueAt(dueAt);
                loan.setStatus("ISSUED");
                loan.setCreatedBy(createdBy);

                int loanId = loanDao.create(loan);
                if (loanId <= 0) throw new BorrowException("Failed to create loan record");

                // 7) update copy status to ISSUED
                boolean updated = copyDao.updateStatus(copyId, "ISSUED");
                if (!updated) throw new BorrowException("Failed to mark copy as ISSUED");

                // 8) if reservation existed and first is this member -> mark reservation FULFILLED
                if (waitingCount > 0) {
                    List<Reservation> list = reservationDao.findByBook(bookId);
                    if (list != null && !list.isEmpty() && list.get(0).getMemberId() == memberId) {
                        reservationDao.updateStatus(list.get(0).getReservationId(), "FULFILLED", null, null);
                    }
                }

                c.commit();
                return loanId;
            } catch (Exception ex) {
                try { c.rollback(); } catch (Exception ignored) {}
                if (ex instanceof BorrowException) throw (BorrowException) ex;
                throw new BorrowException("Error issuing copy: " + ex.getMessage(), ex);
            } finally {
                try { c.setAutoCommit(true); } catch (Exception ignored) {}
            }
        } catch (BorrowException be) {
            throw be;
        } catch (Exception e) {
            throw new BorrowException("DB error issuing copy", e);
        }
    }
}
