package bd.ac.teestauniversity.library.service;

import bd.ac.teestauniversity.library.dao.MemberDao;
import bd.ac.teestauniversity.library.dao.MemberDaoImpl;
import bd.ac.teestauniversity.library.dao.ReservationDao;
import bd.ac.teestauniversity.library.model.Reservation;
import bd.ac.teestauniversity.library.util.DataSourceFactory;
import bd.ac.teestauniversity.library.util.EmailService;
import bd.ac.teestauniversity.library.dao.ReservationDaoImpl;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public class ReservationNotificationService {

    private final ReservationDao reservationDao;
    private final MemberDao memberDao;
    private final EmailService emailService;
    private final DataSource ds;

    // expiration window minutes (how long the notified member has to pick up)
    private final int holdExpireMinutes = 48 * 60; // 48 hours default. adjust if needed.

    public ReservationNotificationService(DataSource ds) {
        this.ds = ds;
        this.reservationDao = new ReservationDaoImpl(ds);
        this.memberDao = new MemberDaoImpl(ds);
        this.emailService = new EmailService();
    }

    /**
     * Notify the first waiting member for a specific book (if any).
     * Sets reservation.status = NOTIFIED, sets notified_at and expires_at.
     * Sends an email with pickup instructions.
     *
     * Returns true if someone was notified, false if no waiting list.
     */
    public boolean notifyNextWaiting(int bookId) {
        List<Reservation> list = reservationDao.findByBook(bookId);
        if (list == null || list.isEmpty()) return false;

        // find first WAITING entry
        Reservation toNotify = null;
        for (Reservation r : list) {
            if ("WAITING".equalsIgnoreCase(r.getStatus())) {
                toNotify = r;
                break;
            }
        }
        if (toNotify == null) return false;

        int memberId = toNotify.getMemberId();
        var maybeMember = memberDao.findById(memberId);
        String email = maybeMember.map(m -> m.getContact()).orElse(null);
        // assumption: member.contact holds email; change if your schema differs

        LocalDateTime now = LocalDateTime.now(ZoneId.systemDefault());
        LocalDateTime expires = now.plusMinutes(holdExpireMinutes);

        // update DB
        boolean ok = reservationDao.updateStatus(toNotify.getReservationId(), "NOTIFIED", now, expires);
        if (!ok) return false;

        // send email (best-effort; failures should not throw for now)
        if (email != null && !email.isEmpty()) {
            String subject = "Library hold available: Book ID " + bookId;
            String body = "Dear user,\n\nThe book you reserved (Book ID: " + bookId + ") is now available for pickup.\n" +
                    "Please collect within " + (holdExpireMinutes/60) + " hours. Reservation expires at: " + expires + "\n\n" +
                    "Regards,\nTeesta University Library";
            try {
                emailService.sendSimple(email, subject, body);
            } catch (Exception ex) {
                // log and continue (you can extend to retry or mark notification_failed)
                System.err.println("Failed to send reservation email to " + email + ": " + ex.getMessage());
            }
        }

        return true;
    }

    /**
     * Scan reservations for expired holds (status=NOTIFIED and expires_at < now).
     * For each expired: mark CANCELLED and then notify next waiting member (recursively).
     */
    public void processExpiredHolds() {
        // fetch all reservations by some query via DAO: we don't have dedicated method, so use findByBook across all books is expensive.
        // Instead: ReservationDaoImpl can be extended; for now, iterate reservations for each book id present in DB.
        // Simplify by selecting ALL reservations and filtering — acceptable for small datasets.
        var allBooks = new bd.ac.teestauniversity.library.dao.BookDaoImpl(ds).findAll(10000, 0);
        for (var book : allBooks) {
            List<Reservation> list = reservationDao.findByBook(book.getBookId());
            if (list == null || list.isEmpty()) continue;
            for (Reservation r : list) {
                if ("NOTIFIED".equalsIgnoreCase(r.getStatus()) && r.getExpiresAt() != null && r.getExpiresAt().isBefore(LocalDateTime.now(ZoneId.systemDefault()))) {
                    // mark cancelled
                    reservationDao.updateStatus(r.getReservationId(), "CANCELLED", r.getNotifiedAt(), r.getExpiresAt());
                    // notify next waiting person for this book
                    notifyNextWaiting(book.getBookId());
                    break; // after cancelling this one we notified next; move to next book
                }
            }
        }
    }
}
