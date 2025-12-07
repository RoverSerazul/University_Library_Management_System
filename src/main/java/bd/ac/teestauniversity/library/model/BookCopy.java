package bd.ac.teestauniversity.library.model;

import java.time.LocalDate;

public class BookCopy {
    private int copyId;
    private int bookId;
    private String barcode;
    private LocalDate acquisitionDate;
    private String status; // AVAILABLE, ISSUED, LOST, DAMAGED

    // getters/setters
    public int getCopyId() { return copyId; }
    public void setCopyId(int copyId) { this.copyId = copyId; }
    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public LocalDate getAcquisitionDate() { return acquisitionDate; }
    public void setAcquisitionDate(LocalDate acquisitionDate) { this.acquisitionDate = acquisitionDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
