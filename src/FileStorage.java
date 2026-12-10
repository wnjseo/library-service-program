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

public class FileStorage {
    private static final String[] BOOK_HEADER = {"bookID", "bookTitle", "author", "publisher"};
    private static final String[] MEMBER_HEADER = {"memberID", "memberName"};
    private static final String[] LOAN_HEADER = {"bookID", "memberID", "loanDate", "dueDate", "returnDate"};

    private final File directory;

    public FileStorage(File directory) { this.directory = directory; }

    public boolean prepareDirectory() {
        if (!directory.isDirectory() && !directory.mkdir()) {
            System.out.println("데이터 폴더를 만들 수 없습니다: " + directory);
            return false;
        }

        return true;
    }

    public HashMap<String, Book> loadBooks() {
        HashMap<String, Book> books = new HashMap<>();
        ArrayList<String[]> rows = readRows("books.csv", BOOK_HEADER);
        if (rows == null)
            return null;

        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);

            try {
                Book book = new Book(row[0], row[1], row[2], row[3]);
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
        HashMap<String, Member> members = new HashMap<>();
        ArrayList<String[]> rows = readRows("members.csv", MEMBER_HEADER);
        if (rows == null)
            return null;

        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);

            try {
                Member member = new Member(row[0], row[1]);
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
            catch (IllegalArgumentException | DateTimeException e) {
                System.out.println("loans.csv " + (i + 2) + "행: " + e.getMessage());
                return null;
            }
        }

        return loans;
    }

    public boolean saveBooks(HashMap<String, Book> books) {
        ArrayList<String[]> rows = new ArrayList<>();

        for (Book book : books.values())
            rows.add(new String[]{ book.getBookID(), book.getBookTitle(), book.getAuthor(), book.getPublisher() });

        return writeRows("books.csv", BOOK_HEADER, rows);
    }

    public boolean saveMembers(HashMap<String, Member> members) {
        ArrayList<String[]> rows = new ArrayList<>();

        for (Member member : members.values())
            rows.add(new String[]{member.getMemberID(), member.getMemberName()});

        return writeRows("members.csv", MEMBER_HEADER, rows);
    }

    public boolean saveLoans(ArrayList<Loan> loans) {
        ArrayList<String[]> rows = new ArrayList<>();

        for (Loan loan : loans) {
            String returned = loan.isActive() ? "0" : loan.getReturnDate().toString();
            rows.add(new String[]{loan.getBookID(), loan.getMemberID(), loan.getLoanDate().toString(),
                    loan.getDueDate().toString(), returned});
        }

        return writeRows("loans.csv", LOAN_HEADER, rows);
    }

    // 빈 목록은 첫 실행 또는 데이터 0건, null은 읽기 실패를 뜻한다.
    private ArrayList<String[]> readRows(String name, String[] header) {
        File file = new File(directory, name);

        ArrayList<String[]> rows = new ArrayList<>();
        if (!file.exists())
            return rows;

        int lineNumber = 1;
        try {
            FileReader input = new FileReader(file, StandardCharsets.UTF_8);
            BufferedReader reader = new BufferedReader(input);
            try {
                String first = reader.readLine();
                if (first != null && first.startsWith("\uFEFF"))
                    first = first.substring(1);

                if (!String.join(",", header).equals(first))
                    throw new IllegalArgumentException("CSV 헤더가 올바르지 않습니다.");

                String line;
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    String[] fields = line.split(",", -1);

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
            finally {
                reader.close();
            }
        }
        catch (IOException | IllegalArgumentException e) {
            System.out.println(name + " " + lineNumber + "행: " + e.getMessage());
            return null;
        }

        return rows;
    }

    private boolean writeRows(String name, String[] header, ArrayList<String[]> rows) {
        // 기존 파일을 열기 전에 입력값을 검사한다.
        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                String value = row[i];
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
            FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8);
            try {
                writer.write(String.join(",", header) + "\n");
                for (String[] row : rows)
                    writer.write(String.join(",", row) + "\n");
            }
            finally {
                writer.close();
            }

            return true;
        }
        catch (IOException e) {
            System.out.println("저장 실패: " + name + " / " + e.getMessage());
            return false;
        }
    }
}
