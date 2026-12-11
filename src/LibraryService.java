import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * 도서 등록, 검색, 삭제 / 회원 등록 / 대여, 반납 규칙을 처리하는 클래스.
 * 데이터를 바꿀 때는 먼저 복사본을 만들어 수정하고, 파일 저장에 성공한 뒤에만 메모리의 데이터를 바꾼다.
 * 대여 규칙 위반은 예외로 알리고, Main에서 출력한다.
 */
public class LibraryService {
    private static final int LOAN_PERIOD_DAYS = 14;     // 대여 기간
    private static final int MAX_BOOKS_PER_MEMBER = 3;  // 한 회원이 동시에 빌릴 수 있는 최대 권수

    private final FileStorage storage;
    private HashMap<String, Book> books = new LinkedHashMap<>();      // (도서ID, 도서)
    private HashMap<String, Member> members = new LinkedHashMap<>();  // (회원ID, 회원)
    private ArrayList<Loan> loans = new ArrayList<>();                // 대여 이력

    public LibraryService(FileStorage storage) { this.storage = storage; }

    public boolean loadData() {
        HashMap<String, Book> loadedBooks = storage.loadBooks();
        HashMap<String, Member> loadedMembers = storage.loadMembers();
        if (loadedBooks == null || loadedMembers == null)
            return false;

        ArrayList<Loan> loadedLoans = storage.loadLoans();
        if (loadedLoans == null)
            return false;

        // 새로 읽은 책은 대여 가능, 회원은 0권으로 시작
        for (Loan loan : loadedLoans) {
            Book book = loadedBooks.get(loan.getBookID());
            Member member = loadedMembers.get(loan.getMemberID());

            if ((loan.isActive() && book == null) || member == null) {
                System.out.println("loans.csv에 등록되지 않은 도서 또는 회원이 있습니다: "
                        + loan.getBookID() + " / " + loan.getMemberID());
                return false;
            }

            if (loan.isActive()) {
                if (book.isUnavailable()) {
                    System.out.println("중복된 대여 중 기록이 있습니다: " + book.getBookID());
                    return false;
                }
                if (member.getBorrowedCount() >= MAX_BOOKS_PER_MEMBER) {
                    System.out.println("loans.csv에서 대여 한도를 초과한 회원입니다: " + member.getMemberID());
                    return false;
                }
                book.setBorrowed();
                member.increaseBorrowedCount();
            }
        }

        books = loadedBooks;
        members = loadedMembers;
        loans = loadedLoans;

        return true;  // Main은 이 메서드가 true일 때만 실행
    }

    public Book getBook(String bookID) {
        Book book = books.get(bookID);
        // 등록되지 않은 도서 ID인 경우
        if (book == null)
            throw new IllegalArgumentException("등록되지 않은 도서 ID입니다: " + bookID);

        return book;
    }

    public Member getMember(String memberID) {
        Member member = members.get(memberID);
        // 등록되지 않은 회원 ID인 경우
        if (member == null)
            throw new IllegalArgumentException("등록되지 않은 회원 ID입니다: " + memberID);

        return member;
    }

    public String getHistoryBookTitle(String bookID) {
        Book book = books.get(bookID);

        return book == null ? "삭제된 도서" : book.getBookTitle();  // 삭제된 도서는 예외 대신 "삭제된 도서"로 표시
    }

    public void registerBook(Book book) {
        // 이미 등록된 도서인 경우
        if (books.containsKey(book.getBookID())) {
            throw new IllegalArgumentException("이미 등록된 도서 ID입니다.");
        }

        // 과거 대여 이력이 존재하는 도서인 경우
        for (Loan loan : loans) {
            if (loan.getBookID().equals(book.getBookID())) {
                throw new IllegalArgumentException("과거 대여 이력이 있는 ID입니다. 새 도서 ID를 입력하세요.");
            }
        }

        HashMap<String, Book> updated = new LinkedHashMap<>(books);
        updated.put(book.getBookID(), book);
        if (storage.saveBooks(updated)) {
            books = updated;
            System.out.println("도서를 등록했습니다.");
        }
    }

    public void deleteBook(String bookID) {
        Book book = getBook(bookID);
        // 대여 중인 도서인 경우
        if (book.isUnavailable()) {
            throw new IllegalArgumentException("대여 중인 도서는 삭제할 수 없습니다.");
        }

        HashMap<String, Book> updated = new LinkedHashMap<>(books);
        updated.remove(bookID);
        if (storage.saveBooks(updated)) {
            books = updated;
            System.out.println("도서를 삭제했습니다.");
        }
    }

    public ArrayList<Book> searchBooks(String keyword) {
        String query = keyword.strip().toLowerCase();
        ArrayList<Book> result = new ArrayList<>();

        for (Book book : books.values())
            if (book.getBookTitle().toLowerCase().contains(query))
                result.add(book);

        return result;  // 검색어가 없으면 모든 도서 반환, 결과가 없으면 빈 목록 반환
    }

    public void registerMember(Member member) {
        // 이미 등록된 회원인 경우
        if (members.containsKey(member.getMemberID())) {
            throw new IllegalArgumentException("이미 등록된 회원 ID입니다.");
        }

        HashMap<String, Member> updated = new LinkedHashMap<>(members);
        updated.put(member.getMemberID(), member);
        if (storage.saveMembers(updated)) {
            members = updated;
            System.out.println("회원을 등록했습니다.");
        }
    }

    public void borrowBook(String bookID, String memberID) {
        Book book = getBook(bookID);
        Member member = getMember(memberID);

        // 이미 대여 중인 도서인 경우
        if (book.isUnavailable())
            throw new IllegalArgumentException("이미 대여 중인 도서입니다.");
        // 회원이 대여 한도에 도달한 경우
        if (member.getBorrowedCount() >= MAX_BOOKS_PER_MEMBER)
            throw new IllegalArgumentException("최대 " + MAX_BOOKS_PER_MEMBER + "권까지 대여할 수 있습니다.");

        LocalDate today = LocalDate.now();
        LocalDate dueDate = today.plusDays(LOAN_PERIOD_DAYS);
        ArrayList<Loan> updated = getLoanHistory();
        updated.add(new Loan(bookID, memberID, today, dueDate, null));

        if (saveLoans(updated)) {
            book.setBorrowed();
            member.increaseBorrowedCount();
            System.out.println("대여했습니다. 반납 예정일: " + dueDate);
        }
    }

    public void returnBook(String bookID) {
        Book book = getBook(bookID);

        // 도서의 미반납 기록을 찾아 반납일을 변경
        for (int i = 0; i < loans.size(); i++) {
            Loan loan = loans.get(i);
            if (loan.getBookID().equals(bookID) && loan.isActive()) {
                Member member = getMember(loan.getMemberID());

                ArrayList<Loan> updated = getLoanHistory();
                updated.remove(i);
                updated.add(i, loan.returnedOn(LocalDate.now()));

                if (saveLoans(updated)) {
                    book.setReturned();
                    member.decreaseBorrowedCount();
                    System.out.println("반납했습니다.");
                }

                return;
            }
        }

        throw new IllegalArgumentException("대여 중인 기록이 없는 도서입니다.");  // 현재 대여 중인 기록이 없는 경우
    }

    private boolean saveLoans(ArrayList<Loan> updated) {
        // 파일에 저장이 성공했을 때만 메모리 기록 교체
        if (!storage.saveLoans(updated))
            return false;

        loans = updated;

        return true;
    }

    public ArrayList<Loan> getLoanHistory() {
        return new ArrayList<>(loans);  // 대여 이력 복사본 반환
    }
}
