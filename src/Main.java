import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * 콘솔 메뉴를 보여 주고 입력을 받는 클래스.
 * 입력 처리와 화면 출력만 맡고, 대여 규칙은 LibraryService에 맡긴다.
 * 규칙을 어긴 요청은 LibraryService가 던지는 예외를 받아 안내 문구로 출력한 뒤 메뉴로 돌아간다.
 */
public class Main {
    private final LibraryService service;
    private final Scanner input;

    public Main(LibraryService service, Scanner input) {
        this.service = service;
        this.input = input;
    }

    private static boolean start() {
        FileStorage storage = new FileStorage(new File("data"));
        if (!storage.prepareDirectory())
            return false;

        LibraryService service = new LibraryService(storage);
        if (!service.loadData())
            return false;

        // 터미널과 IDE 양쪽에서 한글 입력이 깨지지 않도록 분기
        try (Scanner input = System.console() == null
                ? new Scanner(System.in, StandardCharsets.UTF_8)
                : new Scanner(System.console().reader())) {
            new Main(service, input).run();
        }

        return true;
    }

    private void run() {
        System.out.println("도서 대여 관리 프로그램");

        while (true) {
            System.out.println();
            System.out.println("1. 도서 등록   2. 도서 검색   3. 회원 등록");
            System.out.println("4. 회원 조회   5. 도서 대여   6. 도서 반납");
            System.out.println("7. 대여 이력   8. 도서 삭제   9. 종료");

            try {
                switch (ask("메뉴 선택")) {
                    case "1":
                        registerBook();
                        break;
                    case "2":
                        searchBooks();
                        break;
                    case "3":
                        registerMember();
                        break;
                    case "4":
                        showMember();
                        break;
                    case "5":
                        borrowBook();
                        break;
                    case "6":
                        returnBook();
                        break;
                    case "7":
                        showHistory();
                        break;
                    case "8":
                        deleteBook();
                        break;
                    case "9":
                        System.out.println("프로그램을 종료합니다.");
                        return;
                    default: System.out.println("1부터 9까지 메뉴 번호를 입력하세요.");
                }
            }
            // 입력 스트림이 끝난 경우
            catch (NoSuchElementException e) {
                System.out.println("\n입력이 종료되어 프로그램을 닫습니다.");
                return;
            }
            // 빈 입력, 대여 규칙 위반, 없는 ID
            catch (IllegalArgumentException e) {
                System.out.println("안내: " + e.getMessage());
            }
        }
    }

    private String ask(String prompt) {
        System.out.print(prompt + ": ");
        System.out.flush();

        return input.nextLine().strip();
    }

    private String required(String label) {
        String value = ask(label);
        // 입력이 빈 경우
        if (value.isEmpty())
            throw new IllegalArgumentException(label + " 항목을 입력하세요.");

        return value;
    }

    private void registerBook() {
        String id = required("도서 ID");
        String title = required("제목");
        String author = required("저자");
        String publisher = required("출판사");
        service.registerBook(new Book(id, title, author, publisher));
    }

    private void searchBooks() {
        ArrayList<Book> result = service.searchBooks(ask("제목 검색어 (전체 조회는 Enter)"));
        if (result.isEmpty())
            System.out.println("검색 결과가 없습니다.");

        for (Book book : result)
            System.out.println(book);
    }

    private void registerMember() {
        String id = required("회원 ID");
        String name = required("회원 이름");
        service.registerMember(new Member(id, name));
    }

    private void showMember() {
        String id = required("회원 ID");
        Member member = service.getMember(id);
        System.out.println(member + " / 대여 중인 책 " + member.getBorrowedCount() + "권");
    }

    private void borrowBook() {
        String bookID = required("도서 ID");
        String memberID = required("회원 ID");
        service.borrowBook(bookID, memberID);
    }

    private void returnBook() {
        service.returnBook(required("도서 ID"));
    }

    private void showHistory() {
        ArrayList<Loan> history = service.getLoanHistory();
        if (history.isEmpty())
            System.out.println("대여 이력이 없습니다.");

        for (Loan loan : history) {
            Member member = service.getMember(loan.getMemberID());
            int overDueDays = loan.getOverdueDays();
            String status;

            if (!loan.isActive())
                status = "반납일 " + loan.getReturnDate();
            else if (overDueDays > 0)
                status = "연체 " + overDueDays + "일";
            else
                status = "대여 중";

            System.out.printf("[%s] %s / %s / 대여일 %s / 반납 예정일 %s / %s\n",
                    loan.getBookID(), service.getHistoryBookTitle(loan.getBookID()),
                    member, loan.getLoanDate(), loan.getDueDate(), status);
        }
    }

    private void deleteBook() {
        Book book = service.getBook(required("삭제할 도서 ID"));
        System.out.println(book);

        if (ask("삭제하려면 Y 입력").equalsIgnoreCase("Y"))
            service.deleteBook(book.getBookID());
        else
            System.out.println("삭제를 취소했습니다.");
    }

    public static void main(String[] args) {
        if (!start())
            System.exit(1);
    }
}
