package bd.ac.teestauniversity.library.service;

public class BorrowException extends RuntimeException {
    public BorrowException(String message) { super(message); }
    public BorrowException(String message, Throwable cause) { super(message, cause); }
}
