/**
 * 도서 한 권을 나타내는 클래스.
 * 제목, 저자, 출판사는 등록 후 바뀌지 않고, 대여 가능 여부만 대여, 반납 상태에 따라 바뀐다.
 * 같은 제목의 책이 여러 권이어도 도서 ID로 구분한다.
 */
public class Book {
    private final String bookID;     // 책 ID
    private final String bookTitle;  // 책 제목
    private final String author;     // 저자
    private final String publisher;  // 출판사
    private boolean available;       // 대여 가능 여부

    public Book(String bookID, String bookTitle, String author, String publisher) {
        // 항목이 비어있는지 검사, 새 책은 대여 가능상태로 시작
        if (bookID == null || bookID.isBlank()
                || bookTitle == null || bookTitle.isBlank()
                || author == null || author.isBlank()
                || publisher == null || publisher.isBlank())
            throw new IllegalArgumentException("도서 ID, 제목, 저자, 출판사를 모두 입력하세요.");

        this.bookID = bookID.strip();
        this.bookTitle = bookTitle.strip();
        this.author = author.strip();
        this.publisher = publisher.strip();
        this.available = true;
    }

    public String getBookID() { return bookID; }
    public String getBookTitle() { return bookTitle; }  
    public String getAuthor() { return author; }
    public String getPublisher() { return publisher; }
    public boolean isUnavailable() { return !available; }

    public void setBorrowed() { available = false; }
    public void setReturned() { available = true; }

    @Override
    public String toString() {
        if (available)
            return "[" + bookID + "] " + bookTitle + " / " + author + " / " + publisher + " / 대여 가능";
        else
            return "[" + bookID + "] " + bookTitle + " / " + author + " / " + publisher + " / 대여 불가";
    }
}