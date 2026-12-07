import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Library implements the Borrowable interface (concept 10)
public class Library implements Borrowable {
    public static final int MAX_BOOKS = 3;      // Final keyword (concept 9)

    private ArrayList<Book> books = new ArrayList<>();
    private ArrayList<Student> students = new ArrayList<>();
    private Librarian librarian = new Librarian("L01", "Head Librarian");
    private ArrayList<String[]> activity = new ArrayList<>();   // {type, text, time}
    private final Database database;

    public Library() throws SQLException {
        database = new Database();
        loadStoredData();
    }

    private void loadStoredData() throws SQLException {
        Map<String, Student> studentsById = new HashMap<>();
        Map<Integer, Book> booksById = new HashMap<>();

        try (Connection connection = database.openConnection()) {
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT id, name FROM Students")) {
                while (rows.next()) {
                    Student student = new Student(rows.getString("id"), rows.getString("name"));
                    students.add(student);
                    studentsById.put(student.getId().toLowerCase(Locale.ROOT), student);
                }
            }

            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT id, title, author, category "
                         + "FROM Books ORDER BY display_order")) {
                while (rows.next()) {
                    Book book = new Book(rows.getInt("id"), rows.getString("title"),
                            rows.getString("author"), rows.getString("category"));
                    books.add(book);
                    booksById.put(book.getId(), book);
                    Book.incrementTotal();
                }
            }

            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT book_id, student_id FROM Loans "
                         + "WHERE returned_at IS NULL")) {
                while (rows.next()) {
                    Book book = booksById.get(rows.getInt("book_id"));
                    Student student = studentsById.get(rows.getString("student_id").toLowerCase(Locale.ROOT));
                    if (book == null || student == null) {
                        throw new SQLException("An active loan refers to a missing book or student.");
                    }
                    book.setIssuedTo(student);
                    student.getBorrowedBooks().add(book);
                }
            }
        }
    }

    public ArrayList<String[]> getActivity() { return activity; }

    private void log(String type, String text) {
        String time = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM, HH:mm"));
        activity.add(new String[]{type, text, time});
    }

    public Librarian getLibrarian() { return librarian; }
    public ArrayList<Book> getBooks() { return books; }
    public ArrayList<Student> getStudents() { return students; }
    public int getStudentCount() { return students.size(); }

    public static int parseId(String text) throws LibraryException {
        if (text == null || text.trim().length() == 0) throw new LibraryException("ID cannot be empty.");
        try {
            int id = Integer.parseInt(text.trim());
            if (id <= 0) throw new LibraryException("ID must be a positive number.");
            return id;
        } catch (NumberFormatException e) {
            throw new LibraryException("Invalid ID: '" + text.trim() + "'. Use numbers only.");
        }
    }

    public void addBook(Book book) throws LibraryException {
        if (book.getTitle().length() == 0 || book.getAuthor().length() == 0)
            throw new LibraryException("Title and author cannot be empty.");
        if (searchBook(book.getId()) != null)
            throw new LibraryException("A book with ID " + book.getId() + " already exists.");

        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO Books(id, title, author, category, display_order) "
                             + "VALUES (?, ?, ?, ?, "
                             + "(SELECT COALESCE(MAX(display_order), 0) + 1 FROM Books))")) {
            statement.setInt(1, book.getId());
            statement.setString(2, book.getTitle());
            statement.setString(3, book.getAuthor());
            statement.setString(4, book.getCategory());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save the book to SQLite.", e);
        }

        books.add(book);
        Book.incrementTotal();
        log("added", "Added \u201c" + book.getTitle() + "\u201d to the collection");
    }

    // Method overloading (concept 4): same name, different parameters
    public Book searchBook(int id) {
        for (Book b : books) if (b.getId() == id) return b;
        return null;
    }

    public ArrayList<Book> searchBook(String title) {
        ArrayList<Book> found = new ArrayList<>();
        String key = title.trim();
        if (key.length() == 0) return found;
        for (Book b : books) {
            if (b.getTitle().equalsIgnoreCase(key)
                    || b.getTitle().toLowerCase().contains(key.toLowerCase())) found.add(b);
        }
        return found;
    }

    public Student findStudent(String id, String name) throws LibraryException {
        if (id == null || id.trim().length() == 0 || name == null || name.trim().length() == 0)
            throw new LibraryException("Student ID and name are required.");
        for (Student s : students) {
            if (s.getId().equalsIgnoreCase(id.trim())) return s;
        }
        return new Student(id.trim(), name.trim());   // not registered until a book is issued
    }

    @Override
    public void issueBook(Book book, Student student) throws LibraryException {
        if (book == null) throw new LibraryException("Book not found.");
        if (!book.isAvailable()) throw new LibraryException("Book is already issued to " + book.getIssuedTo().getName() + ".");
        if (student.getBorrowedBooks().size() >= MAX_BOOKS)
            throw new LibraryException(student.getName() + " has already borrowed " + MAX_BOOKS + " books.");

        saveIssue(book, student);
        book.setIssuedTo(student);
        student.getBorrowedBooks().add(book);
        if (!students.contains(student)) students.add(student);
        log("issued", student.getName() + " borrowed \u201c" + book.getTitle() + "\u201d");
        System.out.println("Issued: " + student.displayDetails());
    }

    private void saveIssue(Book book, Student student) throws LibraryException {
        try (Connection connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO Students(id, name) VALUES (?, ?) ON CONFLICT(id) DO NOTHING")) {
                    statement.setString(1, student.getId());
                    statement.setString(2, student.getName());
                    statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT COUNT(*) FROM Loans WHERE student_id = ? COLLATE NOCASE "
                                + "AND returned_at IS NULL")) {
                    statement.setString(1, student.getId());
                    try (ResultSet rows = statement.executeQuery()) {
                        if (rows.next() && rows.getInt(1) >= MAX_BOOKS) {
                            throw new LibraryException(student.getName() + " has already borrowed "
                                    + MAX_BOOKS + " books.");
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO Loans(book_id, student_id) VALUES (?, ?)")) {
                    statement.setInt(1, book.getId());
                    statement.setString(2, student.getId());
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (LibraryException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new IllegalStateException("Could not save the loan to SQLite.", e);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save the loan to SQLite.", e);
        }
    }

    private static void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Preserve the original operation error.
        }
    }

    @Override
    public void returnBook(Book book) throws LibraryException {
        if (book == null) throw new LibraryException("Book not found.");
        if (book.isAvailable()) throw new LibraryException("This book is not currently issued.");
        Student borrower = book.getIssuedTo();

        try (Connection connection = database.openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE Loans SET returned_at = CURRENT_TIMESTAMP "
                             + "WHERE book_id = ? AND returned_at IS NULL")) {
            statement.setInt(1, book.getId());
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException("The active loan was not found in SQLite.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save the book return to SQLite.", e);
        }

        borrower.getBorrowedBooks().remove(book);
        book.setIssuedTo(null);
        log("returned", borrower.getName() + " returned \u201c" + book.getTitle() + "\u201d");
    }

    public int countIssued() {
        int n = 0;
        for (Book b : books) if (!b.isAvailable()) n++;
        return n;
    }
}
