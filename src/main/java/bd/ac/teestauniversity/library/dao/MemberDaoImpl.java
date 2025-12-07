package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Member;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Complete MemberDaoImpl implementing MemberDao.
 */
public class MemberDaoImpl extends BaseDao implements MemberDao {

    public MemberDaoImpl(DataSource ds) {
        super(ds);
    }

    @Override
    public List<Member> findAll(int limit, int offset) {
        String sql = "SELECT member_id, user_id, member_type, university_id, department, contact FROM members ORDER BY member_id LIMIT ? OFFSET ?";
        List<Member> list = new ArrayList<>();
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Member m = mapRow(rs);
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            throw new DaoException("Error in findAll members", e);
        }
        return list;
    }

    @Override
    public int create(Member m) {
        String sql = "INSERT INTO members (user_id, member_type, university_id, department, contact) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            if (m.getUserId() != null) ps.setInt(1, m.getUserId()); else ps.setNull(1, Types.INTEGER);
            ps.setString(2, m.getMemberType());
            ps.setString(3, m.getUniversityId());
            ps.setString(4, m.getDepartment());
            ps.setString(5, m.getContact());

            int affected = ps.executeUpdate();
            if (affected == 0) throw new DaoException("Insert member failed");
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            throw new DaoException("Error creating member", e);
        }
    }

    @Override
    public boolean update(Member m) {
        String sql = "UPDATE members SET user_id = ?, member_type = ?, university_id = ?, department = ?, contact = ? WHERE member_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            if (m.getUserId() != null) ps.setInt(1, m.getUserId()); else ps.setNull(1, Types.INTEGER);
            ps.setString(2, m.getMemberType());
            ps.setString(3, m.getUniversityId());
            ps.setString(4, m.getDepartment());
            ps.setString(5, m.getContact());
            ps.setInt(6, m.getMemberId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Error updating member", e);
        }
    }

    @Override
    public boolean delete(int memberId) {
        String sql = "DELETE FROM members WHERE member_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Error deleting member", e);
        }
    }

    @Override
    public Optional<Member> findByUniversityId(String universityId) {
        String sql = "SELECT member_id, user_id, member_type, university_id, department, contact FROM members WHERE university_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, universityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DaoException("Error in findByUniversityId", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Member> findById(int memberId) {
        String sql = "SELECT member_id, user_id, member_type, university_id, department, contact FROM members WHERE member_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DaoException("Error findById member", e);
        }
        return Optional.empty();
    }

    @Override
    public int countAll() {
        String sql = "SELECT COUNT(*) AS cnt FROM members";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("cnt");
        } catch (SQLException e) {
            throw new DaoException("Error in countAll", e);
        }
        return 0;
    }

    // helper to map a ResultSet row to Member
    private Member mapRow(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setMemberId(rs.getInt("member_id"));
        int uid = rs.getInt("user_id");
        if (!rs.wasNull()) m.setUserId(uid);
        m.setMemberType(rs.getString("member_type"));
        m.setUniversityId(rs.getString("university_id"));
        m.setDepartment(rs.getString("department"));
        m.setContact(rs.getString("contact"));
        return m;
    }
}
