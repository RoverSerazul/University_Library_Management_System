package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.BorrowLimit;

import java.util.Optional;

public interface BorrowLimitDao {
    Optional<BorrowLimit> findByMemberType(String memberType);
}
