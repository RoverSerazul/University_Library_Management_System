package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Member;
import java.util.List;
import java.util.Optional;

public interface MemberDao {

    /** Return paginated list of members */
    List<Member> findAll(int limit, int offset);

    /** Count all members (used by HomePanel) */
    int countAll();

    /** Create a new member row */
    int create(Member m);

    /** Update an existing member row */
    boolean update(Member m);

    /** Delete member by id */
    boolean delete(int memberId);

    /** Find member by primary key */
    Optional<Member> findById(int memberId);

    /** Find member by university id (student/staff identifier) */
    Optional<Member> findByUniversityId(String universityId);
}
