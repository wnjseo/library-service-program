import java.time.LocalDate;

/**
 * 한 번의 대여 기록을 나타내는 클래스.
 * 반납일이 null이면 아직 반납하지 않은(대여 중인) 기록이다.
 * 필드를 바꿀 수 없으므로, 반납할 때는 returnedOn()으로 새 기록을 만들어 기존 기록과 교체한다.
 */
public class Loan {
    private final String bookID;         // 책 ID
    private final String memberID;       // 회원 ID
    private final LocalDate loanDate;    // 대여일
    private final LocalDate dueDate;     // 만기일
    private final LocalDate returnDate;  // 반납일, 미반납이면 null

    public Loan(String bookID, String memberID, LocalDate loanDate, LocalDate dueDate, LocalDate returnDate) {
        // 대여일, 만기일, 반납일의 날짜 관계 검사
        if (bookID == null || bookID.isBlank()
                || memberID == null || memberID.isBlank() || loanDate == null)
            throw new IllegalArgumentException("도서 ID, 회원 ID, 대여일이 필요합니다.");
        if (dueDate == null || dueDate.isBefore(loanDate))
            throw new IllegalArgumentException("만기일은 대여일과 같거나 이후여야 합니다.");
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

    public int getOverdueDays() {
        LocalDate today = LocalDate.now();

        // 이미 반납했거나 만기일 전이면 0
        if (!isActive() || !today.isAfter(dueDate))
            return 0;
        // 미반납이고 기한이 지났으면 지난 일수를 반환한다.
        else
            return (int)(today.toEpochDay() - dueDate.toEpochDay());
    }

    public Loan returnedOn(LocalDate date) {
        // 파일 저장에 성공한 뒤 기존 기록을 교체할 수 있도록 새 기록을 반환
        if (!isActive() || date == null)
            throw new IllegalArgumentException("대여 중인 기록과 반납일이 필요합니다.");

        return new Loan(bookID, memberID, loanDate, dueDate, date);
    }
}
