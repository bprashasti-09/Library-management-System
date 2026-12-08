public class Book {
    private int id;
    private String title, author, category;
    private Student issuedTo;   // null means available

    public Book(int id, String title, String author, String category) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
    }
    public int getId() { return id; }
    public Student getIssuedTo() { return issuedTo; }
    public void setIssuedTo(Student student) { issuedTo = student; }

    // Student details are included only for a logged-in librarian.
    public String toJson(boolean showStudent) {
        String json = "{\"id\":" + id + ",\"title\":" + Main.quote(title)
                + ",\"author\":" + Main.quote(author) + ",\"category\":" + Main.quote(category);
        if (issuedTo == null) {
            return json + ",\"status\":\"Available\"}";
        }
        json = json + ",\"status\":\"Issued\"";
        if (showStudent) {
            json = json + ",\"studentName\":" + Main.quote(issuedTo.getName())
                    + ",\"usn\":" + Main.quote(issuedTo.getId());
        }
        return json + "}";
    }
}
