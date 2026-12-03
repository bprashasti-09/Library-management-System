// Interface (OOP concept 10) - Objects as parameters (concept 5)
public interface Borrowable {
    void issueBook(Book book, Student student) throws LibraryException;
    void returnBook(Book book) throws LibraryException;
}
