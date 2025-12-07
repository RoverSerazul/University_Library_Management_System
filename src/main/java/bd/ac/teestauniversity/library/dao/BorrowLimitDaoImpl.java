package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.BorrowLimit;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Optional;

public class BorrowLimitDaoImpl extends BaseDao implements BorrowLimitDao {

    public BorrowLimitDaoImpl(DataSource ds) { super(ds); }

    @Override
    public Optional<BorrowLimit> findByMemberType(String memberType) {
        String sql = "SELECT * FROM borrow_limits WHERE member_type = ?";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, memberType);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BorrowLimit bl = new BorrowLimit();
                    bl.setLimitId(rs.getInt("limit_id"));
                    bl.setMemberType(rs.getString("member_type"));
                    bl.setMaxBooks(rs.getInt("max_books"));
                    bl.setMaxDays(rs.getInt("max_days"));
                    bl.setFinePerDay(rs.getDouble("fine_per_day"));
                    return Optional.of(bl);
                }
            }
        } catch (SQLException e) { throw new DaoException("Error findByMemberType", e); }
        return Optional.empty();
    }
}
