package bookstore;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.List;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Database {
    // Opens a connection using environment variables so each developer can use
    // their own MySQL account without committing credentials to the repository.
    Connection connect() throws SQLException {
        String url = System.getenv().getOrDefault("BOOKSTORE_DB_URL", "jdbc:mysql://localhost:3306/bookstore");
        String user = System.getenv().getOrDefault("BOOKSTORE_DB_USER", "root");
        String password = System.getenv().getOrDefault("BOOKSTORE_DB_PASSWORD", "");
        return DriverManager.getConnection(url, user, password);
    }

    int login(String email, char[] password) throws SQLException {
        String sql = "SELECT CustomerID, Email, Password FROM Customers";
        try (
                Connection connection = connect();
                Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                if (email.trim().equalsIgnoreCase(rows.getString("Email"))
                        && matches(password, rows.getString("Password"))) {
                    return rows.getInt("CustomerID");
                }
            }
        }
        return 0;

    }

    UserProfile userProfile(int customerId) throws SQLException {
        String sql = "SELECT CustomerID, CustomerName, Email, Role FROM Customers WHERE CustomerID = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return new UserProfile(rows.getInt("CustomerID"), rows.getString("CustomerName"),
                            rows.getString("Email"), rows.getString("Role"));
                }
            }
        }
        return null;
    }

    void updateProfile(int customerId, String customerName, String email) throws SQLException {
        String name = customerName == null ? "" : customerName.trim();
        String address = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (name.isBlank()) throw new SQLException("Full name is required.");
        if (!address.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new SQLException("Enter a valid email address.");
        String sql = "UPDATE Customers SET CustomerName = ?, Email = ? WHERE CustomerID = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, address);
            statement.setInt(3, customerId);
            if (statement.executeUpdate() != 1) throw new SQLException("Profile could not be updated.");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SQLException("That email address is already in use.", e);
        }
    }

    int reviewCount() throws SQLException {
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM Reviews");
                ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        }
    }

    static final class UserProfile {
        final int id;
        final String name;
        final String email;
        final String role;

        UserProfile(int id, String name, String email, String role) {
            this.id = id;
            this.name = name == null ? "" : name.trim();
            this.email = email == null ? "" : email.trim();
            this.role = role == null ? "CUSTOMER" : role.trim();
        }
    }

    int register(String customerName, String email, char[] password) throws SQLException {
        String name = customerName == null ? "" : customerName.trim();
        String address = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (name.isBlank() || address.isBlank())
            throw new SQLException("Name and email are required.");
        if (password == null || password.length < 6)
            throw new SQLException("Password must contain at least 6 characters.");

        String sql = "INSERT INTO Customers (CustomerName, Email, Password) VALUES (?, ?, ?)";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, address);
            statement.setString(3, hashPassword(password));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SQLException("That email is already registered.", e);
        }
        throw new SQLException("Account could not be created.");
    }

    boolean isAdmin(int customerId) throws SQLException {
        String sql = "SELECT Role FROM Customers WHERE CustomerID = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() && "ADMIN".equalsIgnoreCase(rows.getString("Role"));
            }
        }
    }

    // Stored password: random salt and PBKDF2 hash, both written as hex.
    static boolean matches(char[] password, String stored) throws SQLException {
        if (stored == null || !stored.matches("[0-9a-f]{32}:[0-9a-f]{64}"))
            return false;
        HexFormat hex = HexFormat.of();
        String[] parts = stored.split(":");
        PBEKeySpec spec = new PBEKeySpec(password, hex.parseHex(parts[0]), 600_000, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(hash, hex.parseHex(parts[1]));
        } catch (GeneralSecurityException e) {
            throw new SQLException("Password verification unavailable.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String hashPassword(char[] password) throws SQLException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        PBEKeySpec spec = new PBEKeySpec(password, salt, 600_000, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            HexFormat hex = HexFormat.of();
            return hex.formatHex(salt) + ":" + hex.formatHex(hash);
        } catch (GeneralSecurityException e) {
            throw new SQLException("Password hashing unavailable.", e);
        } finally {
            spec.clearPassword();
        }
    }

    String search(String keyword) throws SQLException {
        String sql = """
                SELECT b.BookID, b.Title, a.AuthorName, b.Genre, b.Price
                FROM Books b INNER JOIN Authors a ON b.AuthorID = a.AuthorID
                WHERE LOWER(b.Title) LIKE CONCAT('%', ?, '%')
                   OR LOWER(a.AuthorName) LIKE CONCAT('%', ?, '%')
                   OR LOWER(b.Genre) LIKE CONCAT('%', ?, '%')
                ORDER BY b.Title
                """;
        String term = keyword.trim().toLowerCase(Locale.ROOT);
        StringBuilder books = new StringBuilder();
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, term);
            statement.setString(2, term);
            statement.setString(3, term);
            try (ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                int bookId = rows.getInt("BookID");
                String title = rows.getString("Title");
                String author = rows.getString("AuthorName");
                String genre = rows.getString("Genre");
                books.append(bookId).append(" | ").append(title).append(" | ").append(author).append(" | ")
                        .append(genre).append(" | $").append(rows.getString("Price")).append("\n");
            }
            }
        }
        return books.length() == 0 ? "No books found." : books.toString();
    }

    String orderHistory(int customerId) throws SQLException {
        String sql = """
                SELECT o.OrderID, o.OrderDate, o.OrderStatus, o.TotalAmount,
                       COALESCE(GROUP_CONCAT(CONCAT(oi.Quantity, 'x ', b.Title)
                           ORDER BY b.Title SEPARATOR ', '), 'No items') AS Items
                FROM Orders o
                LEFT JOIN OrderItems oi ON oi.OrderID = o.OrderID
                LEFT JOIN Books b ON b.BookID = oi.BookID
                WHERE o.CustomerID = ?
                GROUP BY o.OrderID, o.OrderDate, o.OrderStatus, o.TotalAmount
                ORDER BY o.OrderDate DESC, o.OrderID DESC
                """;
        StringBuilder output = new StringBuilder();
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    output.append("Order ").append(rows.getInt("OrderID"))
                            .append(" | ").append(rows.getDate("OrderDate"))
                            .append(" | ").append(rows.getString("OrderStatus"))
                            .append(" | ").append(rows.getString("Items"))
                            .append(" | $").append(rows.getBigDecimal("TotalAmount")).append("\n");
                }
            }
        }
        return output.length() == 0 ? "No orders found." : output.toString();
    }

    int placeOrder(int customerId, int bookId, int quantity) throws SQLException {
        // The order header and its line item are saved in one transaction so a
        // failed insert cannot leave an incomplete order in the database.
        if (quantity <= 0) throw new SQLException("Quantity must be greater than zero.");
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal price;
                String bookSql = "SELECT Price FROM Books WHERE BookID = ? FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(bookSql)) {
                    statement.setInt(1, bookId);
                    try (ResultSet rows = statement.executeQuery()) {
                        if (!rows.next()) throw new SQLException("Book ID not found.");
                        price = rows.getBigDecimal("Price");
                    }
                }

                BigDecimal total = price.multiply(BigDecimal.valueOf(quantity));
                int orderId;
                String orderSql = """
                        INSERT INTO Orders (CustomerID, OrderDate, TotalAmount, OrderStatus)
                        VALUES (?, CURRENT_DATE, ?, 'Pending')
                        """;
                try (PreparedStatement statement = connection.prepareStatement(orderSql,
                        Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, customerId);
                    statement.setBigDecimal(2, total);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Order ID was not generated.");
                        orderId = keys.getInt(1);
                    }
                }

                String itemSql = "INSERT INTO OrderItems (OrderID, BookID, Quantity, Price) VALUES (?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(itemSql)) {
                    statement.setInt(1, orderId);
                    statement.setInt(2, bookId);
                    statement.setInt(3, quantity);
                    statement.setBigDecimal(4, price);
                    statement.executeUpdate();
                }
                connection.commit();
                return orderId;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    String reviewsForBook(int bookId) throws SQLException {
        String sql = """
                SELECT b.Title, r.Rating, r.ReviewText, c.CustomerName
                FROM Reviews r JOIN Customers c ON c.CustomerID = r.CustomerID
                JOIN Books b ON b.BookID = r.BookID
                WHERE r.BookID = ?
                ORDER BY r.ReviewID DESC
                """;
        StringBuilder output = new StringBuilder();
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, bookId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    output.append(rows.getString("Title")).append(" | ")
                            .append(rows.getString("CustomerName")).append(" | ")
                            .append(rows.getInt("Rating")).append("/5 | ")
                            .append(rows.getString("ReviewText")).append("\n");
                }
            }
        }
        return output.length() == 0 ? "No reviews found." : output.toString();
    }

    String allReviews() throws SQLException {
        String sql = """
                SELECT b.Title, r.Rating, r.ReviewText, c.CustomerName
                FROM Reviews r JOIN Customers c ON c.CustomerID = r.CustomerID
                JOIN Books b ON b.BookID = r.BookID
                ORDER BY r.ReviewID DESC
                """;
        StringBuilder output = new StringBuilder();
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                output.append(rows.getString("Title")).append(" | ")
                        .append(rows.getString("CustomerName")).append(" | ")
                        .append(rows.getInt("Rating")).append("/5 | ")
                        .append(rows.getString("ReviewText")).append("\n");
            }
        }
        return output.length() == 0 ? "No reviews found." : output.toString();
    }

    List<BookChoice> bookChoices() throws SQLException {
        List<BookChoice> choices = new ArrayList<>();
        String sql = "SELECT BookID, Title FROM Books ORDER BY Title";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                choices.add(new BookChoice(rows.getInt("BookID"), rows.getString("Title")));
            }
        }
        return choices;
    }

    static final class BookChoice {
        private final int id;
        private final String title;

        BookChoice(int id, String title) {
            this.id = id;
            this.title = title;
        }

        int id() {
            return id;
        }

        @Override
        public String toString() {
            return title + "  (#" + id + ")";
        }
    }

    static final class BookDetails {
        final int id;
        final String title;
        final String genre;
        final BigDecimal price;
        final int authorId;

        BookDetails(int id, String title, String genre, BigDecimal price, int authorId) {
            this.id = id;
            this.title = title;
            this.genre = genre;
            this.price = price;
            this.authorId = authorId;
        }
    }

    BookDetails bookDetails(int bookId) throws SQLException {
        String sql = "SELECT BookID, Title, Genre, Price, AuthorID FROM Books WHERE BookID = ?";
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, bookId);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    return new BookDetails(rows.getInt("BookID"), rows.getString("Title"),
                            rows.getString("Genre"), rows.getBigDecimal("Price"), rows.getInt("AuthorID"));
                }
            }
        }
        throw new SQLException("Book ID not found.");
    }

    void addReview(int customerId, int bookId, int rating, String reviewText) throws SQLException {
        if (rating < 1 || rating > 5) throw new SQLException("Rating must be between 1 and 5.");
        if (reviewText == null || reviewText.isBlank()) throw new SQLException("Review text is required.");
        String sql = "INSERT INTO Reviews (CustomerID, BookID, Rating, ReviewText) VALUES (?, ?, ?, ?)";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setInt(2, bookId);
            statement.setInt(3, rating);
            statement.setString(4, reviewText.trim());
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SQLException("You may review each book only once, and the book must exist.", e);
        }
    }

    int addBook(int customerId, String title, String genre, BigDecimal price, int authorId) throws SQLException {
        // Database-side authorization is repeated here so admin writes cannot
        // be reached by bypassing the Swing interface.
        requireAdmin(customerId);
        String sql = "INSERT INTO Books (Title, Genre, Price, AuthorID) VALUES (?, ?, ?, ?)";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, title.trim());
            statement.setString(2, genre.trim());
            statement.setBigDecimal(3, price);
            statement.setInt(4, authorId);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SQLException("Author ID was not found or the book data is invalid.", e);
        }
        throw new SQLException("Book could not be added.");
    }

    void updateBook(int customerId, int bookId, String title, String genre, BigDecimal price, int authorId)
            throws SQLException {
        requireAdmin(customerId);
        String sql = "UPDATE Books SET Title = ?, Genre = ?, Price = ?, AuthorID = ? WHERE BookID = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title.trim());
            statement.setString(2, genre.trim());
            statement.setBigDecimal(3, price);
            statement.setInt(4, authorId);
            statement.setInt(5, bookId);
            if (statement.executeUpdate() == 0) throw new SQLException("Book ID not found.");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SQLException("Author ID was not found or the book data is invalid.", e);
        }
    }

    void deleteBook(int customerId, int bookId) throws SQLException {
        // Reviews can be removed with their book, but ordered books remain
        // protected by the Books-to-OrderItems foreign-key restriction.
        requireAdmin(customerId);
        String deleteReviews = "DELETE FROM Reviews WHERE BookID = ?";
        String deleteBook = "DELETE FROM Books WHERE BookID = ?";
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement reviews = connection.prepareStatement(deleteReviews);
                    PreparedStatement book = connection.prepareStatement(deleteBook)) {
                reviews.setInt(1, bookId);
                reviews.executeUpdate();
                book.setInt(1, bookId);
                if (book.executeUpdate() == 0) throw new SQLException("Book ID not found.");
                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                if (e instanceof SQLIntegrityConstraintViolationException) {
                    throw new SQLException("This book cannot be deleted because it is used by an order.", e);
                }
                if (e instanceof SQLException sqlException) throw sqlException;
                throw new SQLException("Book could not be deleted.", e);
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    void updateOrderStatus(int customerId, int orderId, String status) throws SQLException {
        requireAdmin(customerId);
        if (status == null || status.isBlank()) throw new SQLException("Order status is required.");
        String sql = "UPDATE Orders SET OrderStatus = ? WHERE OrderID = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.trim());
            statement.setInt(2, orderId);
            if (statement.executeUpdate() == 0) throw new SQLException("Order ID not found.");
        }
    }

    private void requireAdmin(int customerId) throws SQLException {
        if (!isAdmin(customerId)) throw new SQLException("Administrator access is required.");
    }
}
