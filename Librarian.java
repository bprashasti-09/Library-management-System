public class Librarian extends User {
    public Librarian(String id, String name) {
        super(id, name);
    }

    @Override   // Method overriding (concept 7)
    public String displayDetails() {
        return "Librarian[" + id + ", " + name + "]";
    }
}
