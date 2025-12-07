package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.BookCopy;

import java.util.List;
import java.util.Optional;

public interface BookCopyDao {
    Optional<BookCopy> findById(int copyId);
    Optional<BookCopy> findByBarcode(String barcode);
    List<BookCopy> findByBookId(int bookId);
    int create(BookCopy copy);
    boolean updateStatus(int copyId, String status);
    boolean deleteById(int copyId);
    int countAll();
}
