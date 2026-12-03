import java.util.ArrayList;

// Library implements the Borrowable interface (concept 10)
public class Library implements Borrowable {
    public static final int MAX_BOOKS = 3;      // Final keyword (concept 9)

    private ArrayList<Book> books = new ArrayList<>();
    private ArrayList<Student> students = new ArrayList<>();
    private Librarian librarian = new Librarian("L01", "Head Librarian");
    private ArrayList<String[]> activity = new ArrayList<>();   // {type, text, time}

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
        book.setIssuedTo(student);
        student.getBorrowedBooks().add(book);
        if (!students.contains(student)) students.add(student);
        log("issued", student.getName() + " borrowed \u201c" + book.getTitle() + "\u201d");
        System.out.println("Issued: " + student.displayDetails());
    }

    @Override
    public void returnBook(Book book) throws LibraryException {
        if (book == null) throw new LibraryException("Book not found.");
        if (book.isAvailable()) throw new LibraryException("This book is not currently issued.");
        Student borrower = book.getIssuedTo();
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
