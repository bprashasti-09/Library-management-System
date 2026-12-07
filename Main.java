
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

// Simple Java web server (com.sun.net.httpserver) + JSON API for the HTML front end
public class Main {
   static Library lib;

    public static void main(String[] args) throws Exception {
        lib = new Library(); // Initialize the library instance
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", Main::page);
        server.createContext("/api", Main::api);
        server.start();
        System.out.println(lib.getLibrarian().displayDetails());
        System.out.println("Library Management System running at http://localhost:8080");
    }

    static String q(String s) {   // JSON string with escaping
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    static String list(List<Book> books) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < books.size(); i++) sb.append(i > 0 ? "," : "").append(books.get(i).toJson());
        return sb.append("]").toString();
    }

    static String msg(boolean ok, String text) {
        return "{\"ok\":" + ok + ",\"message\":" + q(text) + "}";
    }

    static void send(HttpExchange e, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        e.getResponseHeaders().set("Cache-Control", "no-store");
        e.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        e.sendResponseHeaders(code, b.length);
        try (OutputStream o = e.getResponseBody()) { o.write(b); }
    }

    // Serves static files (index.html, style.css, ...) from the "web" folder
    static void page(HttpExchange e) throws IOException {
        String path = e.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        Path base = Paths.get("web").toAbsolutePath().normalize();
        Path file = base.resolve(path.substring(1)).normalize();
        if (!file.startsWith(base) || !Files.isRegularFile(file)) {
            send(e, 404, "text/plain", "Not found");
            return;
        }

        String name = file.getFileName().toString();
        String type = name.endsWith(".css") ? "text/css"
                    : name.endsWith(".js") ? "text/javascript"
                    : name.endsWith(".html") ? "text/html"
                    : "application/octet-stream";
        send(e, 200, type, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    static Map<String, String> params(HttpExchange e) throws IOException {
        String raw = e.getRequestURI().getRawQuery();
        if (e.getRequestMethod().equals("POST"))
            raw = new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> m = new HashMap<>();
        if (raw == null) return m;
        for (String p : raw.split("&")) {
            String[] kv = p.split("=", 2);
            if (kv.length == 2) m.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return m;
    }

    static void api(HttpExchange e) throws IOException {
        Map<String, String> p = params(e);
        String json;
        int code = 200;
        try {
            switch (e.getRequestURI().getPath()) {
                case "/api/stats":
                    int total = lib.getBooks().size(), issued = lib.countIssued();
                    json = "{\"total\":" + total + ",\"available\":" + (total - issued) + ",\"issued\":" + issued
                            + ",\"students\":" + lib.getStudentCount()
                            + ",\"librarian\":" + q(lib.getLibrarian().getName()) + "}";
                    break;
                case "/api/books":
                    json = list(lib.getBooks());
                    break;
                case "/api/issued":
                    List<Book> out = new ArrayList<>();
                    for (Book b : lib.getBooks()) if (!b.isAvailable()) out.add(b);
                    json = list(out);
                    break;
                case "/api/search":
                    String key = p.getOrDefault("q", "");
                    if (key.trim().length() == 0) throw new LibraryException("Enter something to search for.");
                    List<Book> found = new ArrayList<>();
                    if ("id".equals(p.get("type"))) {
                        Book b = lib.searchBook(Library.parseId(key));
                        if (b != null) found.add(b);
                    } else {
                        found = lib.searchBook(key);
                    }
                    json = list(found);
                    break;
                case "/api/activity":
                    StringBuilder sb = new StringBuilder("[");
                    ArrayList<String[]> act = lib.getActivity();
                    for (int i = act.size() - 1, n = 0; i >= 0 && n < 8; i--, n++)
                        sb.append(n > 0 ? "," : "").append("{\"type\":" + q(act.get(i)[0]) + ",\"text\":" + q(act.get(i)[1])
                                + ",\"time\":" + q(act.get(i)[2]) + "}");
                    json = sb.append("]").toString();
                    break;
                case "/api/students":
                    StringBuilder st = new StringBuilder("[");
                    int k = 0;
                    for (Student stu : lib.getStudents()) {
                        st.append(k++ > 0 ? "," : "").append("{\"id\":" + q(stu.getId()) + ",\"name\":" + q(stu.getName()) + ",\"borrowed\":[");
                        ArrayList<Book> bb = stu.getBorrowedBooks();
                        for (int j = 0; j < bb.size(); j++) st.append(j > 0 ? "," : "").append(q(bb.get(j).getTitle()));
                        st.append("]}");
                    }
                    json = st.append("]").toString();
                    break;
                case "/api/add":
                    lib.addBook(new Book(Library.parseId(p.get("id")), p.getOrDefault("title", ""), p.getOrDefault("author", ""), p.getOrDefault("category", "General")));
                    json = msg(true, "Book added successfully.");
                    break;
                case "/api/issue":
                    Book book = lib.searchBook(Library.parseId(p.get("bookId")));
                    Student s = lib.findStudent(p.get("studentId"), p.get("studentName"));
                    lib.issueBook(book, s);
                    json = msg(true, "Book issued to " + s.getName() + ".");
                    break;
                case "/api/return":
                    lib.returnBook(lib.searchBook(Library.parseId(p.get("bookId"))));
                    json = msg(true, "Book returned successfully.");
                    break;
                default:
                    code = 404;
                    json = msg(false, "Unknown request.");
            }
        } catch (LibraryException ex) {            // our own exception: shown to the user
            code = 400;
            json = msg(false, ex.getMessage());
        } catch (Exception ex) {                   // anything unexpected
            code = 500;
            json = msg(false, "Something went wrong on the server.");
        }
        send(e, code, "application/json", json);
    }
}
