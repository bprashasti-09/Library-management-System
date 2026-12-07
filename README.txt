Library Management System (Java mini project)
Requires JDK 11 or newer.

1. Open a terminal in this folder (the one containing Main.java).
2. Compile:  javac -cp "lib/sqlite-jdbc-3.54.1.0 (1).jar" *.java
3. Run:      java -cp ".;lib/sqlite-jdbc-3.54.1.0 (1).jar" Main
4. Open http://localhost:8080 in your browser.

Books, students, and issue/return records are stored in database/library.sqlite and remain available after the server restarts.