package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Reservation;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReservationDaoImpl implements ReservationDao {

    private final DataSource ds;

    public ReservationDaoImpl(DataSource ds) {
        this.ds = ds;
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setReservationId(rs.getInt("reservation_id"));
        r.setBookId(rs.getInt("book_id"));
        r.setMemberId(rs.getInt("member_id"));
        r.setRequestedAt(rs.getTimestamp("requested_at").toLocalDateTime());
        r.setStatus(rs.getString("status"));
        Timestamp n = rs.getTimestamp("notified_at");
        r.setNotifiedAt(n == null ? null : n.toLocalDateTime());
        Timestamp e = rs.getTimestamp("expires_at");
        r.setExpiresAt(e == null ? null : e.toLocalDateTime());
        return r;
    }

    @Override
    public List<Reservation> findByBook(int bookId) {
        String sql = "SELECT * FROM reservations WHERE book_id = ? ORDER BY requested_at ASC";
        List<Reservation> list = new ArrayList<>();

        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return list;
    }

    @Override
    public int countWaitingByBook(int bookId) {
        String sql = "SELECT COUNT(*) FROM reservations WHERE book_id = ? AND status = 'WAITING'";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    @Override
    public boolean updateStatus(int reservationId, String status,
                                LocalDateTime notifiedAt,
                                LocalDateTime expiresAt) {
        String sql =
                "UPDATE reservations SET status = ?, notified_at = ?, expires_at = ? WHERE reservation_id = ?";

        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, status);

            if (notifiedAt != null)
                ps.setTimestamp(2, Timestamp.valueOf(notifiedAt));
            else
                ps.setNull(2, Types.TIMESTAMP);

            if (expiresAt != null)
                ps.setTimestamp(3, Timestamp.valueOf(expiresAt));
            else
                ps.setNull(3, Types.TIMESTAMP);

            ps.setInt(4, reservationId);

            return ps.executeUpdate() == 1;

        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    @Override
    public Optional<Reservation> findById(int reservationId) {
        String sql = "SELECT * FROM reservations WHERE reservation_id = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return Optional.empty();
    }

    @Override
    public int create(Reservation r) {
        String sql =
                "INSERT INTO reservations (book_id, member_id, requested_at, status, notified_at, expires_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection c = ds.getConnection();
             PreparedStatement ps =
                     c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, r.getBookId());
            ps.setInt(2, r.getMemberId());
            ps.setTimestamp(3, Timestamp.valueOf(r.getRequestedAt()));
            ps.setString(4, r.getStatus());
            ps.setNull(5, Types.TIMESTAMP);
            ps.setNull(6, Types.TIMESTAMP);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return -1;
    }
}
