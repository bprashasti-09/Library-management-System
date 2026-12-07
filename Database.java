import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private static final String URL = "jdbc:sqlite:database/library.sqlite";
    public Database() throws SQLException {
        try {
            Files.createDirectories(Paths.get("database"));
        } catch (IOException e) {
            throw new SQLException("Could not create the database folder.", e);
        }

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS Books ("
                    + "id INTEGER PRIMARY KEY,"
                    + "title TEXT NOT NULL,"
                    + "author TEXT NOT NULL,"
                    + "category TEXT NOT NULL DEFAULT 'General',"
                    + "display_order INTEGER NOT NULL UNIQUE"
                    + ")");
            statement.execute("CREATE TABLE IF NOT EXISTS Students ("
                    + "id TEXT PRIMARY KEY COLLATE NOCASE,"
                    + "name TEXT NOT NULL"
                    + ")");
            statement.execute("CREATE TABLE IF NOT EXISTS Loans ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "book_id INTEGER NOT NULL REFERENCES Books(id),"
                    + "student_id TEXT NOT NULL REFERENCES Students(id),"
                    + "issued_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "returned_at TEXT"
                    + ")");
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS one_active_loan_per_book "
                    + "ON Loans(book_id) WHERE returned_at IS NULL");
        }
    }

    public Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(URL);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
        return connection;
    }
}
