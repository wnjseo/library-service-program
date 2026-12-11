import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * 도서, 회원, 대여 기록을 UTF-8 CSV 파일로 저장하고 불러오는 클래스.
 * 파일 처리만 맡는다.
 */
public class FileStorage {
    // 각 CSV 파일의 첫 줄
    private static final String[] BOOK_HEADER = {"bookID", "bookTitle", "author", "publisher"};
    private static final String[] MEMBER_HEADER = {"memberID", "memberName"};
    private static final String[] LOAN_HEADER = {"bookID", "memberID", "loanDate", "dueDate", "returnDate"};

    private final File directory;  // CSV 파일을 저장하는 폴더

    public FileStorage(File directory) { this.directory = directory; }

    public boolean prepareDirectory() {
        // 데이터 폴더를 생성할 수 없는 경우
        if (!directory.isDirectory() && !directory.mkdir()) {
            System.out.println("데이터 폴더를 만들 수 없습니다: " + directory);
            return false;
        }

        return true;
    }

    public HashMap<String, Book> loadBooks() {
        HashMap<String, Book> books = new LinkedHashMap<>();
        ArrayList<String[]> rows = readRows("books.csv", BOOK_HEADER);
        if (rows == null)
            return null;

        // books.csv 파일을 읽어 도서 목록 생성
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);

            try {
                Book book = new Book(row[0], row[1], row[2], row[3]);
                // 중복 도서 ID가 존재하는 경우
                if (books.containsKey(book.getBookID()))
                    throw new IllegalArgumentException("중복 도서 ID: " + book.getBookID());

                books.put(book.getBookID(), book);
            }
            catch (IllegalArgumentException e) {
                System.out.println("books.csv " + (i + 2) + "행: " + e.getMessage());
                return null;
            }
        }

        return books;
    }

    public HashMap<String, Member> loadMembers() {
        HashMap<String, Member> members = new LinkedHashMap<>();
        ArrayList<String[]> rows = readRows("members.csv", MEMBER_HEADER);
        if (rows == null)
            return null;

        // members.csv 파일을 읽어 회원 목록 생성
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);

            try {
                Member member = new Member(row[0], row[1]);
                // 중복 회원 ID가 존재하는 경우
                if (members.containsKey(member.getMemberID()))
                    throw new IllegalArgumentException("중복 회원 ID: " + member.getMemberID());

                members.put(member.getMemberID(), member);
            }
            catch (IllegalArgumentException e) {
                System.out.println("members.csv " + (i + 2) + "행: " + e.getMessage());
                return null;
            }
        }

        return members;
    }

    public ArrayList<Loan> loadLoans() {
        ArrayList<Loan> loans = new ArrayList<>();
        ArrayList<String[]> rows = readRows("loans.csv", LOAN_HEADER);
        if (rows == null)
            return null;

        // loans.csv 파일을 읽어 대여 기록 생성
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);

            try {
                LocalDate loanDate = LocalDate.parse(row[2]);
                LocalDate dueDate = LocalDate.parse(row[3]);
                LocalDate returnDate = null;
                if (!row[4].equals("0") && !row[4].isEmpty())
                    returnDate = LocalDate.parse(row[4]);
                loans.add(new Loan(row[0], row[1], loanDate, dueDate, returnDate));
            }
            // 날짜 형식이 잘못되었거나 날짜 관계가 맞지 않는 경우
            catch (IllegalArgumentException | DateTimeException e) {
                System.out.println("loans.csv " + (i + 2) + "행: " + e.getMessage());
                return null;
            }
        }

        return loans;
    }

    public boolean saveBooks(HashMap<String, Book> books) {
        ArrayList<String[]> rows = new ArrayList<>();
        
        // 도서 목록을 books.csv에 저장
        for (Book book : books.values())
            rows.add(new String[]{ book.getBookID(), book.getBookTitle(), book.getAuthor(), book.getPublisher() });

        return writeRows("books.csv", BOOK_HEADER, rows);
    }

    public boolean saveMembers(HashMap<String, Member> members) {
        ArrayList<String[]> rows = new ArrayList<>();

        // 회원 목록을 members.csv에 저장
        for (Member member : members.values())
            rows.add(new String[]{member.getMemberID(), member.getMemberName()});

        return writeRows("members.csv", MEMBER_HEADER, rows);
    }

    public boolean saveLoans(ArrayList<Loan> loans) {
        ArrayList<String[]> rows = new ArrayList<>();

        // 대여 기록을 loans.csv에 저장
        for (Loan loan : loans) {
            String returned = loan.isActive() ? "0" : loan.getReturnDate().toString();
            rows.add(new String[]{loan.getBookID(), loan.getMemberID(), loan.getLoanDate().toString(),
                    loan.getDueDate().toString(), returned});
        }

        return writeRows("loans.csv", LOAN_HEADER, rows);
    }

    private ArrayList<String[]> readRows(String name, String[] header) {
        File file = new File(directory, name);

        ArrayList<String[]> rows = new ArrayList<>();
        if (!file.exists())
            return rows;

        int lineNumber = 1;  // 현재 읽고 있는 파일의 행 번호
        try {
            FileReader input = new FileReader(file, StandardCharsets.UTF_8);
            try (BufferedReader reader = new BufferedReader(input)) {
                String first = reader.readLine();
                // BOM 문자 제거
                if (first != null && first.startsWith("\uFEFF"))
                    first = first.substring(1);
                if (!String.join(",", header).equals(first))
                    throw new IllegalArgumentException("CSV 헤더가 올바르지 않습니다.");

                String line;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    String[] fields = line.split(",", -1);  // 끝의 빈 칸도 열로 세기 위해 limit를 -1로 설정

                    if (fields.length != header.length)
                        throw new IllegalArgumentException("열 개수가 맞지 않습니다. 항목 안에 쉼표가 있는지 확인하세요.");

                    for (int i = 0; i < fields.length; i++) {
                        String value = fields[i];
                        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\""))
                            fields[i] = value.substring(1, value.length() - 1).replace("\"\"", "\"");
                    }
                    rows.add(fields);
                }
            }
        }
        catch (IOException | IllegalArgumentException e) {
            System.out.println(name + " " + lineNumber + "행: " + e.getMessage());
            return null;
        }

        return rows;
    }

    private boolean writeRows(String name, String[] header, ArrayList<String[]> rows) {
        // 기존 파일을 열기 전에 입력값을 검사
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                String value = row[i];
                // readRows()의 파싱이 깨지지 않도록 쉼표와 줄바꿈 차단
                if (value.contains(",") || value.contains("\n") || value.contains("\r")) {
                    System.out.println("저장할 수 없습니다. " + header[i] + " 항목은 쉼표 없이 한 줄로 입력하세요.");
                    return false;
                }
                if (value.contains("\""))
                    row[i] = "\"" + value.replace("\"", "\"\"") + "\"";
            }
        }

        File file = new File(directory, name);
        try {
            try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(String.join(",", header) + "\n");
                for (String[] row : rows)
                    writer.write(String.join(",", row) + "\n");
            }

            return true;
        }
        catch (IOException e) {
            System.out.println("저장 실패: " + name + " / " + e.getMessage());
            return false;
        }
    }
}
