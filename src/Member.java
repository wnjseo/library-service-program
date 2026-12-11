/**
 * 도서를 빌리는 회원을 나타내는 클래스.
 * 회원 ID와 이름은 등록 후 바뀌지 않고, 현재 빌린 권수만 대여, 반납에 따라 바뀐다.
 */
public class Member {
    private final String memberID;   // 회원 ID
    private final String memberName; // 회원 이름
    private int borrowedCount;       // 현재 반납하지 않은 책의 권수

    public Member(String memberID, String memberName) {
        // 항목이 비어있는지 검사, 대여 권수는 0권으로 시작
        if (memberID == null || memberID.isBlank()
                || memberName == null || memberName.isBlank())
            throw new IllegalArgumentException("회원 ID와 이름을 모두 입력하세요.");

        this.memberID = memberID.strip();
        this.memberName = memberName.strip();
        this.borrowedCount = 0;
    }

    public String getMemberID() { return memberID; }
    public String getMemberName() { return memberName; }
    public int getBorrowedCount() { return borrowedCount; }

    public void increaseBorrowedCount() { borrowedCount++; }
    public void decreaseBorrowedCount() {
        // 이미 대여 권수가 0권인 경우
        if (borrowedCount == 0)
            throw new IllegalArgumentException("현재 대여 중인 책이 없습니다.");
        borrowedCount--;
    }

    @Override
    public String toString() {
        return "[" + memberID + "] " + memberName;
    }
}