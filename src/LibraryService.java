import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class LibraryService {
    private static final int LOAN_PERIOD_DAYS = 14;
    private static final int MAX_BOOKS_PER_MEMBER = 3;

    private final FileStorage storage;
    private HashMap<String, Book> books = new LinkedHashMap<>();
    private HashMap<String, Member> members = new LinkedHashMap<>();
    private ArrayList<Loan> loans = new ArrayList<>();

    public LibraryService(FileStorage storage) { this.storage = storage; }

    // Main은 이 메서드가 true일 때만 메뉴를 연다.
    public boolean loadData() {
        HashMap<String, Book> loadedBooks = storage.loadBooks();
        HashMap<String, Member> loadedMembers = storage.loadMembers();
        if (loadedBooks == null || loadedMembers == null)
            return false;

        ArrayList<Loan> loadedLoans = storage.loadLoans();
        if (loadedLoans == null)
            return false;

        // 새로 읽은 책은 대여 가능, 회원은 0권으로 시작한다.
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

        return true;
    }

    public Book getBook(String bookID) {
        Book book = books.get(bookID);
        if (book == null)
            throw new IllegalArgumentException("등록되지 않은 도서 ID입니다: " + bookID);

        return book;
    }

    public Member getMember(String memberID) {
        Member member = members.get(memberID);
        if (member == null)
            throw new IllegalArgumentException("등록되지 않은 회원 ID입니다: " + memberID);

        return member;
    }

    public String getHistoryBookTitle(String bookID) {
        Book book = books.get(bookID);

        return book == null ? "삭제된 도서" : book.getBookTitle();
    }

    public void registerBook(Book book) {
        if (books.containsKey(book.getBookID())) {
            throw new IllegalArgumentException("이미 등록된 도서 ID입니다.");
        }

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

        return result;
    }

    public void registerMember(Member member) {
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

        if (book.isUnavailable()) {
            throw new IllegalArgumentException("이미 대여 중인 도서입니다.");
        }
        if (member.getBorrowedCount() >= MAX_BOOKS_PER_MEMBER) {
            throw new IllegalArgumentException("최대 " + MAX_BOOKS_PER_MEMBER + "권까지 대여할 수 있습니다.");
        }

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

        throw new IllegalArgumentException("대여 중인 기록이 없는 도서입니다.");
    }

    private boolean saveLoans(ArrayList<Loan> updated) {
        if (!storage.saveLoans(updated))
            return false;

        loans = updated;

        return true;
    }

    public ArrayList<Loan> getLoanHistory() { return new ArrayList<>(loans); }
}
