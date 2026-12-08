public class Library {
    private Book[] books = new Book[100];
    private int count = 0;

    // Method overloading: find by number, or by the text typed in a form.
    public Book findBook(int id) {
        for (int i = 0; i < count; i++) {
            if (books[i].getId() == id) {
                return books[i];
            }
        }
        return null;
    }

    public Book findBook(String idText) throws LibraryException {
        Book book = findBook(parseId(idText));
        if (book == null) {
            throw new LibraryException("Book not found.");
        }
        return book;
    }

    private int parseId(String text) throws LibraryException {
        try {
            int id = Integer.parseInt(text.trim());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            // handled by the throw below
        }
        throw new LibraryException("Book ID must be a positive number.");
    }

    private void require(String value) throws LibraryException {
        if (value.trim().length() == 0) {
            throw new LibraryException("Please fill in all fields.");
        }
    }

    public void addBook(String idText, String title, String author, String category)
            throws LibraryException {
        int id = parseId(idText);
        require(title);
        require(author);
        require(category);
        if (findBook(id) != null) {
            throw new LibraryException("A book with this ID already exists.");
        }
        if (count == books.length) {
            throw new LibraryException("The library is full.");
        }
        books[count] = new Book(id, title.trim(), author.trim(), category.trim());
        count++;
    }

    public void issueBook(String idText, String name, String usn) throws LibraryException {
        require(name);
        require(usn);
        Book book = findBook(idText);
        if (book.getIssuedTo() != null) {
            throw new LibraryException("This book is already issued.");
        }
        int borrowed = 0;
        for (int i = 0; i < count; i++) {
            Student s = books[i].getIssuedTo();
            if (s != null && s.getId().equalsIgnoreCase(usn.trim())) {
                borrowed++;
            }
        }
        if (borrowed >= 3) {
            throw new LibraryException("This student already has 3 books.");
        }
        book.setIssuedTo(new Student(usn.trim().toUpperCase(), name.trim()));
    }

    public void returnBook(String idText) throws LibraryException {
        Book book = findBook(idText);
        if (book.getIssuedTo() == null) {
            throw new LibraryException("This book is not currently issued.");
        }
        book.setIssuedTo(null);
    }

    public String toJson(boolean showStudent) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                json.append(",");
            }
            json.append(books[i].toJson(showStudent));
        }
        return json.append("]").toString();
    }
}
