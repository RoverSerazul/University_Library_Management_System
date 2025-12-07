package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.Book;
import java.util.List;
import java.util.Optional;

public interface BookDao {
    Optional<Book> findById(int bookId);
    List<Book> findAll(int limit, int offset);
    int countAll();
    int create(Book book);
    boolean update(Book book);
    boolean delete(int bookId);
}
