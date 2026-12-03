// Base class for Student and Librarian (Inheritance - concept 6)
public class User {
    protected String id;
    protected String name;

    public User(String id, String name) {      // Constructor (concept 2)
        this.id = id;                          // this keyword (concept 3)
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    public String displayDetails() {
        return "User[" + id + ", " + name + "]";
    }
}
