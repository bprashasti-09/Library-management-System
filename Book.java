
public class Book {
    private static int totalBooks = 0;          // Static keyword

    private int id;
    private String title;
    private String author;
    private String category;
    private Student issuedTo;                   // null means the book is available

    public Book(int id, String title, String author) {      // Constructor overloading
        this(id, title, author, "General");
    }

    public Book(int id, String title, String author, String category) {
        this.id = id;
        this.title = title.trim();
        this.author = author.trim();
        this.category = category.trim().length() == 0 ? "General" : category.trim();
    }

    public static void incrementTotal() { totalBooks++; }
    public static int getTotalBooks() { return totalBooks; }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getCategory() { return category; }
    public Student getIssuedTo() { return issuedTo; }
    public void setIssuedTo(Student s) { this.issuedTo = s; }
    public boolean isAvailable() { return issuedTo == null; }

    public String toJson() {
        String s = "{\"id\":" + id + ",\"title\":" + Main.q(title) + ",\"author\":" + Main.q(author)
                + ",\"category\":" + Main.q(category) + ",\"status\":\"" + (isAvailable() ? "Available" : "Issued") + "\"";
        if (!isAvailable()) {
            s += ",\"studentId\":" + Main.q(issuedTo.getId()) + ",\"studentName\":" + Main.q(issuedTo.getName());
        }
        return s + "}";
    }
}
