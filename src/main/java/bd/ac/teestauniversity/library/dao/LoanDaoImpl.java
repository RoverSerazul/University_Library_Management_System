package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Loan;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LoanDaoImpl extends BaseDao implements LoanDao {

    public LoanDaoImpl(DataSource ds) { super(ds); }

    @Override
    public Optional<Loan> findById(int loanId) {
        String sql = "SELECT * FROM loans WHERE loan_id = ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, loanId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) { throw new DaoException("Error findById loans", e); }
        return Optional.empty();
    }

    @Override
    public List<Loan> findActiveByMember(int memberId) {
        String sql = "SELECT * FROM loans WHERE member_id = ? AND status IN ('ISSUED','OVERDUE')";
        List<Loan> list = new ArrayList<>();
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) { throw new DaoException("Error findActiveByMember", e); }
        return list;
    }

    @Override
    public Optional<Loan> findActiveByCopy(int copyId) {
        String sql = "SELECT * FROM loans WHERE copy_id = ? AND status IN ('ISSUED','OVERDUE')";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, copyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) { throw new DaoException("Error findActiveByCopy", e); }
        return Optional.empty();
    }

    @Override
    public int create(Loan loan) {
        String sql = "INSERT INTO loans (copy_id, member_id, issued_at, due_at, status, created_by) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, loan.getCopyId());
            ps.setInt(2, loan.getMemberId());
            ps.setTimestamp(3, Timestamp.valueOf(loan.getIssuedAt()));
            ps.setTimestamp(4, Timestamp.valueOf(loan.getDueAt()));
            ps.setString(5, loan.getStatus());
            if (loan.getCreatedBy() != null) ps.setInt(6, loan.getCreatedBy());
            else ps.setNull(6, Types.INTEGER);
            int affected = ps.executeUpdate();
            if (affected == 0) throw new DaoException("Insert loan failed");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) { throw new DaoException("Error create loan", e); }
    }

    @Override
    public boolean markReturned(int loanId, String status, double fineAccrued) {
        String sql = "UPDATE loans SET returned_at = ?, status = ?, fine_accrued = ?, updated_at = ? WHERE loan_id = ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(2, status);
            ps.setDouble(3, fineAccrued);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(5, loanId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { throw new DaoException("Error markReturned", e); }
    }

    @Override
    public int countActiveLoansByMember(int memberId) {
        String sql = "SELECT COUNT(*) AS cnt FROM loans WHERE member_id = ? AND status IN ('ISSUED','OVERDUE')";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("cnt");
            }
        } catch (SQLException e) { throw new DaoException("Error countActiveLoansByMember", e); }
        return 0;
    }

    private Loan mapRow(ResultSet rs) throws SQLException {
        Loan l = new Loan();
        l.setLoanId(rs.getInt("loan_id"));
        l.setCopyId(rs.getInt("copy_id"));
        l.setMemberId(rs.getInt("member_id"));
        Timestamp t = rs.getTimestamp("issued_at");
        if (t != null) l.setIssuedAt(t.toLocalDateTime());
        t = rs.getTimestamp("due_at");
        if (t != null) l.setDueAt(t.toLocalDateTime());
        t = rs.getTimestamp("returned_at");
        if (t != null) l.setReturnedAt(t.toLocalDateTime());
        l.setFineAccrued(rs.getDouble("fine_accrued"));
        l.setStatus(rs.getString("status"));
        int cb = rs.getInt("created_by");
        if (!rs.wasNull()) l.setCreatedBy(cb);
        Timestamp ut = rs.getTimestamp("updated_at");
        if (ut != null) l.setUpdatedAt(ut.toLocalDateTime());
        return l;
    }
}
