package bd.ac.teestauniversity.library.model;

import java.time.LocalDateTime;

public class FineRecord {
    private int fineId;
    private Integer loanId; // nullable
    private int memberId;
    private double amount;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private String paidBy;
    private String note;
    private String status; // UNPAID, PAID, WAIVED

    // getters/setters
    public int getFineId() { return fineId; }
    public void setFineId(int fineId) { this.fineId = fineId; }
    public Integer getLoanId() { return loanId; }
    public void setLoanId(Integer loanId) { this.loanId = loanId; }
    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public String getPaidBy() { return paidBy; }
    public void setPaidBy(String paidBy) { this.paidBy = paidBy; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
