public class Librarian extends User {
    private String password;
    public Librarian(String id, String name, String password) {
        super(id, name);
        this.password = password;
    }
    public boolean checkLogin(String id, String password) {
        return getId().equals(id) && this.password.equals(password);
    }
}
