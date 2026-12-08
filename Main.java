import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.UUID;

// Starts the web server and answers the requests sent by the web page.
public class Main {
    private static Library library = new Library();
    private static Librarian librarian = new Librarian("LIB001", "Head Librarian", "lib123");
    private static String session = null;   // secret given to the logged-in librarian

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 8080), 0);
        server.createContext("/", new RequestHandler());   // every request comes here
        server.start();
        System.out.println("Library Management System running at http://localhost:8080");
    }

    // The server calls handle() for every request.
    // Addresses starting with /api are library requests, the rest are web page files.
    static class RequestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (exchange.getRequestURI().getPath().startsWith("/api")) {
                handleApi(exchange);
            } else {
                sendFile(exchange);
            }
        }
    }

    // ---------- Sending responses ----------

    private static void sendText(HttpExchange exchange, int code, String type, String text)
            throws IOException {
        sendBytes(exchange, code, type, text.getBytes("UTF-8"));
    }

    private static void sendBytes(HttpExchange exchange, int code, String type, byte[] data)
            throws IOException {
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.sendResponseHeaders(code, data.length);
        OutputStream output = exchange.getResponseBody();
        output.write(data);
        output.close();
    }

    // Sends index.html, style.css, etc. from the "web" folder.
    private static void sendFile(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }
        File file = new File("web" + path);

        // Security check: ".." could be used to reach files outside the web folder.
        if (path.contains("..") || !file.isFile()) {
            sendText(exchange, 404, "text/plain", "Not found");
            return;
        }

        String type = "application/octet-stream";
        if (path.endsWith(".html")) {
            type = "text/html";
        } else if (path.endsWith(".css")) {
            type = "text/css";
        } else if (path.endsWith(".js")) {
            type = "text/javascript";
        }
        sendBytes(exchange, 200, type, Files.readAllBytes(file.toPath()));
    }

    // ---------- Reading request data ----------

    // GET data is in the URL; POST data is in the request body.
    private static String readRequestData(HttpExchange exchange) throws IOException {
        if (exchange.getRequestMethod().equals("POST")) {
            return new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
        }
        return exchange.getRequestURI().getRawQuery();
    }

    // Data looks like: bookId=5&usn=1AB23
    // Returns the value for the given name, or "" if it is not present.
    private static String getValue(String data, String name) throws IOException {
        if (data == null) {
            return "";
        }
        String[] pairs = data.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String[] parts = pairs[i].split("=", 2);
            if (parts.length == 2 && URLDecoder.decode(parts[0], "UTF-8").equals(name)) {
                return URLDecoder.decode(parts[1], "UTF-8");   // turns %20 or + into a space
            }
        }
        return "";
    }

    // Puts quotes around a string and escapes special characters.
    // Book.java calls this method, so it must stay public static.
    public static String quote(String text) {
        String safe = text.replace("\\", "\\\\");   // backslash must be done first
        safe = safe.replace("\"", "\\\"");
        safe = safe.replace("\n", "\\n");
        safe = safe.replace("\r", "\\r");
        safe = safe.replace("\t", "\\t");
        return "\"" + safe + "\"";
    }

    // ---------- Login check ----------

    // The browser sends the cookie back with every request.
    private static boolean isLoggedIn(HttpExchange exchange) {
        String cookie = exchange.getRequestHeaders().getFirst("Cookie");
        if (session == null || cookie == null) {
            return false;
        }
        String[] parts = cookie.split(";");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].trim().equals("session=" + session)) {
                return true;
            }
        }
        return false;
    }

    private static void setCookie(HttpExchange exchange, String value) {
        exchange.getResponseHeaders().set("Set-Cookie",
                "session=" + value + "; Path=/; HttpOnly; SameSite=Strict");
    }

    // ---------- API requests ----------

    private static void handleApi(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        boolean loggedIn = isLoggedIn(exchange);
        int code = 200;
        String message = "";

        // These two requests only read information (the book list is public).
        if (path.equals("/api/books")) {
            sendText(exchange, 200, "application/json", library.toJson(loggedIn));
            return;
        }
        if (path.equals("/api/session")) {
            sendText(exchange, 200, "application/json", "{\"loggedIn\":" + loggedIn + "}");
            return;
        }

        try {
            String data = readRequestData(exchange);

            if (!exchange.getRequestMethod().equals("POST")) {
                code = 405;
                message = "Use POST.";
            } else if (path.equals("/api/login")) {
                if (librarian.checkLogin(getValue(data, "id"), getValue(data, "password"))) {
                    session = UUID.randomUUID().toString();
                    setCookie(exchange, session);
                    message = "Login successful.";
                } else {
                    code = 401;
                    message = "Wrong librarian ID or password.";
                }
            } else if (!loggedIn) {   // everything below is for the librarian only
                code = 401;
                message = "Please log in as librarian.";
            } else if (path.equals("/api/logout")) {
                session = null;
                setCookie(exchange, "; Max-Age=0");
                message = "Logged out.";
            } else if (path.equals("/api/add")) {
                library.addBook(getValue(data, "id"), getValue(data, "title"),
                        getValue(data, "author"), getValue(data, "category"));
                message = "Book added successfully.";
            } else if (path.equals("/api/issue")) {
                library.issueBook(getValue(data, "bookId"),
                        getValue(data, "studentName"), getValue(data, "usn"));
                message = "Book issued successfully.";
            } else if (path.equals("/api/return")) {
                library.returnBook(getValue(data, "bookId"));
                message = "Book returned successfully.";
            } else {
                code = 404;
                message = "Unknown request.";
            }
        } catch (LibraryException e) {
            code = 400;
            message = e.getMessage();
        } catch (IllegalArgumentException e) {   // badly encoded form data
            code = 400;
            message = "Invalid request.";
        }

        String json = "{\"ok\":" + (code == 200) + ",\"message\":" + quote(message) + "}";
        sendText(exchange, code, "application/json", json);
    }
}