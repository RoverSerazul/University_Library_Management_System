package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Book;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookDaoImpl extends BaseDao implements BookDao {

    public BookDaoImpl(DataSource ds) {
        super(ds);
    }

    @Override
    public Optional<Book> findById(int bookId) {
        String sql = "SELECT book_id, title, author, publisher, isbn, category, price, total_copies FROM books WHERE book_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DaoException("Error findById", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Book> findAll(int limit, int offset) {
        String sql = "SELECT book_id, title, author, publisher, isbn, category, price, total_copies FROM books ORDER BY book_id LIMIT ? OFFSET ?";
        List<Book> list = new ArrayList<>();
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DaoException("Error findAll", e);
        }
        return list;
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) AS cnt FROM books";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("cnt");
        } catch (SQLException e) {
            throw new DaoException("Error countAll", e);
        }
        return 0;
    }

    @Override
    public int create(Book book) {
        String sql = "INSERT INTO books (title, author, publisher, isbn, category, price, total_copies) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getPublisher());
            ps.setString(4, book.getIsbn());
            ps.setString(5, book.getCategory());
            ps.setDouble(6, book.getPrice());
            ps.setInt(7, book.getTotalCopies());
            int affected = ps.executeUpdate();
            if (affected == 0) throw new DaoException("Insert book failed, no rows affected.");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            throw new DaoException("Error creating book", e);
        }
    }

    @Override
    public boolean update(Book book) {
        String sql = "UPDATE books SET title = ?, author = ?, publisher = ?, isbn = ?, category = ?, price = ?, total_copies = ? WHERE book_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getPublisher());
            ps.setString(4, book.getIsbn());
            ps.setString(5, book.getCategory());
            ps.setDouble(6, book.getPrice());
            ps.setInt(7, book.getTotalCopies());
            ps.setInt(8, book.getBookId());
            int updated = ps.executeUpdate();
            return updated > 0;
        } catch (SQLException e) {
            throw new DaoException("Error updating book", e);
        }
    }

    @Override
    public boolean delete(int bookId) {
        // Prevent deleting if copies exist
        String countSql = "SELECT COUNT(*) FROM book_copies WHERE book_id = ?";
        String deleteSql = "DELETE FROM books WHERE book_id = ?";

        try (Connection c = getConnection();
             PreparedStatement psCount = c.prepareStatement(countSql)) {

            psCount.setInt(1, bookId);
            try (ResultSet rs = psCount.executeQuery()) {
                if (rs.next()) {
                    int copies = rs.getInt(1);
                    if (copies > 0) {
                        // cannot delete while copies exist
                        return false;
                    }
                }
            }

            try (PreparedStatement psDel = c.prepareStatement(deleteSql)) {
                psDel.setInt(1, bookId);
                return psDel.executeUpdate() == 1;
            }

        } catch (SQLException ex) {
            throw new DaoException("Error deleting book", ex);
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.setBookId(rs.getInt("book_id"));
        b.setTitle(rs.getString("title"));
        b.setAuthor(rs.getString("author"));
        b.setPublisher(rs.getString("publisher"));
        b.setIsbn(rs.getString("isbn"));
        b.setCategory(rs.getString("category"));
        b.setPrice(rs.getDouble("price"));
        b.setTotalCopies(rs.getInt("total_copies"));
        return b;
    }
}
