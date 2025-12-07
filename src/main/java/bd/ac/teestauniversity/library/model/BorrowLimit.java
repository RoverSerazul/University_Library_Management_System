package bd.ac.teestauniversity.library.model;

public class BorrowLimit {
    private int limitId;
    private String memberType;
    private int maxBooks;
    private int maxDays;
    private double finePerDay;

    // getters/setters
    public int getLimitId() { return limitId; }
    public void setLimitId(int limitId) { this.limitId = limitId; }
    public String getMemberType() { return memberType; }
    public void setMemberType(String memberType) { this.memberType = memberType; }
    public int getMaxBooks() { return maxBooks; }
    public void setMaxBooks(int maxBooks) { this.maxBooks = maxBooks; }
    public int getMaxDays() { return maxDays; }
    public void setMaxDays(int maxDays) { this.maxDays = maxDays; }
    public double getFinePerDay() { return finePerDay; }
    public void setFinePerDay(double finePerDay) { this.finePerDay = finePerDay; }
}
