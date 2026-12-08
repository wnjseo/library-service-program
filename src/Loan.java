import java.time.LocalDate;

public class Loan {
    private final String bookID;
    private final String memberID;
    private final LocalDate loanDate;
    private final LocalDate dueDate;
    private final LocalDate returnDate;

    public Loan(String bookID, String memberID, LocalDate loanDate, LocalDate dueDate, LocalDate returnDate) {
        if (bookID == null || bookID.isBlank()
                || memberID == null || memberID.isBlank() || loanDate == null)
            throw new IllegalArgumentException("도서 ID, 회원 ID, 대여일이 필요합니다.");
        if (dueDate == null || dueDate.isBefore(loanDate))
            throw new IllegalArgumentException("반납 예정일은 대여일과 같거나 이후여야 합니다.");
        if (returnDate != null && returnDate.isBefore(loanDate))
            throw new IllegalArgumentException("반납일이 대여일보다 빠릅니다.");

        this.bookID = bookID.strip();
        this.memberID = memberID.strip();
        this.loanDate = loanDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
    }

    public String getBookID() { return bookID; }
    public String getMemberID() { return memberID; }
    public LocalDate getLoanDate() { return loanDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public boolean isActive() { return returnDate == null; }

    public int getOverDueDays() {
        LocalDate today = LocalDate.now();

        if (!isActive() || !today.isAfter(dueDate))
            return 0;
        else
            return (int)(today.toEpochDay() - dueDate.toEpochDay());
    }

    // 파일 저장에 성공한 뒤 기존 기록을 교체할 수 있도록 새 기록을 반환한다.
    public Loan returnedOn(LocalDate date) {
        if (!isActive() || date == null) {
            throw new IllegalArgumentException("대여 중인 기록과 반납일이 필요합니다.");
        }
        return new Loan(bookID, memberID, loanDate, dueDate, date);
    }
}
