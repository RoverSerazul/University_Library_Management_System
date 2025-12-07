package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.FineRecord;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FineDaoImpl extends BaseDao implements FineDao {

    public FineDaoImpl(DataSource ds) { super(ds); }

    @Override
    public int create(FineRecord fine) {
        String sql = "INSERT INTO fines (loan_id, member_id, amount, created_at, status, note) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (fine.getLoanId() != null) ps.setInt(1, fine.getLoanId()); else ps.setNull(1, Types.INTEGER);
            ps.setInt(2, fine.getMemberId());
            ps.setDouble(3, fine.getAmount());
            ps.setTimestamp(4, Timestamp.valueOf(fine.getCreatedAt()));
            ps.setString(5, fine.getStatus());
            ps.setString(6, fine.getNote());
            int affected = ps.executeUpdate();
            if (affected == 0) throw new DaoException("Insert fine failed");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) { throw new DaoException("Error create fine", e); }
    }

    @Override
    public List<FineRecord> findUnpaidByMember(int memberId) {
        String sql = "SELECT * FROM fines WHERE member_id = ? AND status = 'UNPAID' ORDER BY created_at";
        List<FineRecord> list = new ArrayList<>();
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) { throw new DaoException("Error findUnpaidByMember", e); }
        return list;
    }

    @Override
    public Optional<FineRecord> findById(int fineId) {
        String sql = "SELECT * FROM fines WHERE fine_id = ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, fineId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) { throw new DaoException("Error findById fine", e); }
        return Optional.empty();
    }

    @Override
    public boolean markPaid(int fineId, String paidBy) {
        String sql = "UPDATE fines SET paid_at = ?, paid_by = ?, status = 'PAID' WHERE fine_id = ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(2, paidBy);
            ps.setInt(3, fineId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { throw new DaoException("Error markPaid fine", e); }
    }

    private FineRecord mapRow(ResultSet rs) throws SQLException {
        FineRecord f = new FineRecord();
        f.setFineId(rs.getInt("fine_id"));
        int loan = rs.getInt("loan_id");
        if (!rs.wasNull()) f.setLoanId(loan);
        f.setMemberId(rs.getInt("member_id"));
        f.setAmount(rs.getDouble("amount"));
        Timestamp t = rs.getTimestamp("created_at");
        if (t != null) f.setCreatedAt(t.toLocalDateTime());
        t = rs.getTimestamp("paid_at");
        if (t != null) f.setPaidAt(t.toLocalDateTime());
        f.setPaidBy(rs.getString("paid_by"));
        f.setNote(rs.getString("note"));
        f.setStatus(rs.getString("status"));
        return f;
    }
}
