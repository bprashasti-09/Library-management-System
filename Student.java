import java.util.ArrayList;

public class Student extends User {
    private ArrayList<Book> borrowedBooks = new ArrayList<>();

    public Student(String id, String name) {
        super(id, name);
    }

    public ArrayList<Book> getBorrowedBooks() { return borrowedBooks; }

    @Override   // Method overriding (concept 7)
    public String displayDetails() {
        return "Student[" + id + ", " + name + ", books borrowed: " + borrowedBooks.size() + "]";
    }
}
