package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Loan;

import java.util.List;
import java.util.Optional;

public interface LoanDao {
    Optional<Loan> findById(int loanId);
    List<Loan> findActiveByMember(int memberId);
    Optional<Loan> findActiveByCopy(int copyId);
    int create(Loan loan); // returns generated loan_id
    boolean markReturned(int loanId, String status, double fineAccrued); // set returned_at, status, fine
    int countActiveLoansByMember(int memberId);
}
