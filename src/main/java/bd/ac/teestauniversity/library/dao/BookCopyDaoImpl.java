package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.BookCopy;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Complete BookCopyDaoImpl with transactional create/delete that keeps books.total_copies consistent.
 */
public class BookCopyDaoImpl extends BaseDao implements BookCopyDao {

    public BookCopyDaoImpl(DataSource ds) {
        super(ds);
    }

    @Override
    public List<BookCopy> findByBookId(int bookId) {
        String sql = "SELECT copy_id, book_id, barcode, acquisition_date, status FROM book_copies WHERE book_id = ? ORDER BY copy_id";
        List<BookCopy> out = new ArrayList<>();
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DaoException("Error finding copies by book", e);
        }
        return out;
    }

    @Override
    public Optional<BookCopy> findById(int copyId) {
        String sql = "SELECT copy_id, book_id, barcode, acquisition_date, status FROM book_copies WHERE copy_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, copyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DaoException("Error finding copy by id", e);
        }
        return Optional.empty();
    }

    @Override
    public int create(BookCopy bc) {
        String insertSql = "INSERT INTO book_copies (book_id, barcode, acquisition_date, status) VALUES (?, ?, ?, ?)";
        String incSql = "UPDATE books SET total_copies = total_copies + 1 WHERE book_id = ?";

        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, bc.getBookId());
                ps.setString(2, bc.getBarcode());
                if (bc.getAcquisitionDate() != null) {
                    ps.setDate(3, Date.valueOf(bc.getAcquisitionDate()));
                } else {
                    ps.setNull(3, Types.DATE);
                }
                ps.setString(4, bc.getStatus());
                int affected = ps.executeUpdate();
                if (affected == 0) {
                    c.rollback();
                    throw new DaoException("Inserting book copy failed, no rows affected.");
                }

                int newId = -1;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) newId = keys.getInt(1);
                }

                // increment books.total_copies
                try (PreparedStatement psInc = c.prepareStatement(incSql)) {
                    psInc.setInt(1, bc.getBookId());
                    psInc.executeUpdate();
                }

                c.commit();
                return newId;
            } catch (SQLException ex) {
                try { c.rollback(); } catch (Exception ignored) {}
                throw new DaoException("Error creating book copy", ex);
            } finally {
                try { c.setAutoCommit(true); } catch (Exception ignored) {}
            }
        } catch (SQLException e) {
            throw new DaoException("DB error creating book copy", e);
        }
    }

    @Override
    public boolean updateStatus(int copyId, String status) {
        String sql = "UPDATE book_copies SET status = ? WHERE copy_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, copyId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DaoException("Error updating copy status", e);
        }
    }

    /**
     * Delete a book copy safely:
     * - refuse to delete if an active loan exists for this copy (ISSUED / OVERDUE)
     * - delete copy and decrement books.total_copies in a single transaction
     */
    @Override
    public boolean deleteById(int copyId) {
        String findSql = "SELECT book_id FROM book_copies WHERE copy_id = ?";
        String loanCheck = "SELECT COUNT(*) FROM loans WHERE copy_id = ? AND status IN ('ISSUED','OVERDUE')";
        String deleteSql = "DELETE FROM book_copies WHERE copy_id = ?";
        String decBookSql = "UPDATE books SET total_copies = total_copies - 1 WHERE book_id = ?";

        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            int bookId;

            // 1) find book_id for this copy
            try (PreparedStatement pFind = c.prepareStatement(findSql)) {
                pFind.setInt(1, copyId);
                try (ResultSet rs = pFind.executeQuery()) {
                    if (!rs.next()) {
                        c.rollback();
                        return false; // copy not found
                    }
                    bookId = rs.getInt("book_id");
                }
            }

            // 2) check active loans
            try (PreparedStatement psCheck = c.prepareStatement(loanCheck)) {
                psCheck.setInt(1, copyId);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        c.rollback();
                        return false; // active loan exists -> cannot delete
                    }
                }
            }

            // 3) delete copy
            try (PreparedStatement psDel = c.prepareStatement(deleteSql)) {
                psDel.setInt(1, copyId);
                int deleted = psDel.executeUpdate();
                if (deleted != 1) {
                    c.rollback();
                    return false;
                }
            }

            // 4) decrement total_copies
            try (PreparedStatement psDec = c.prepareStatement(decBookSql)) {
                psDec.setInt(1, bookId);
                psDec.executeUpdate();
            }

            c.commit();
            return true;
        } catch (SQLException ex) {
            try { /* try rollback */ } catch (Exception ignored) {}
            throw new DaoException("Error deleting book copy", ex);
        }
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM book_copies";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            throw new DaoException("Error counting book copies", e);
        }
        return 0;
    }

    @Override
    public Optional<BookCopy> findByBarcode(String barcode) {
        String sql = "SELECT copy_id, book_id, barcode, acquisition_date, status FROM book_copies WHERE barcode = ?";

        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, barcode);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Error finding copy by barcode", e);
        }

        return Optional.empty();
    }

    // Helper to map a row to BookCopy model
    private BookCopy mapRow(ResultSet rs) throws SQLException {
        BookCopy bc = new BookCopy();
        bc.setCopyId(rs.getInt("copy_id"));
        bc.setBookId(rs.getInt("book_id"));
        bc.setBarcode(rs.getString("barcode"));
        Date d = rs.getDate("acquisition_date");
        if (d != null) bc.setAcquisitionDate(d.toLocalDate());
        bc.setStatus(rs.getString("status"));
        return bc;
    }
}
