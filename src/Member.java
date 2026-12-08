public class Member {
    private final String memberID;
    private final String memberName;
    private int borrowedCount;

    public Member(String memberID, String memberName) {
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
        if (borrowedCount == 0)
            throw new IllegalArgumentException("현재 대여 중인 책이 없습니다.");
        borrowedCount--;
    }

    @Override
    public String toString() {
        return "[" + memberID + "] " + memberName;
    }
}