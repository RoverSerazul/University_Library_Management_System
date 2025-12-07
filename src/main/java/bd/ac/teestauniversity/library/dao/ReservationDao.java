package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Reservation;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationDao {

    List<Reservation> findByBook(int bookId);

    int countWaitingByBook(int bookId);

    boolean updateStatus(int reservationId, String status,
                         LocalDateTime notifiedAt,
                         LocalDateTime expiresAt);

    Optional<Reservation> findById(int reservationId);

    int create(Reservation reservation);
}
