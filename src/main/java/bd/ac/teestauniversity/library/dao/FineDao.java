package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.FineRecord;

import java.util.List;
import java.util.Optional;

public interface FineDao {
    int create(FineRecord fine);
    List<FineRecord> findUnpaidByMember(int memberId);
    Optional<FineRecord> findById(int fineId);
    boolean markPaid(int fineId, String paidBy);
}
