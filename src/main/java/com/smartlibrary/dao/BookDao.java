package com.smartlibrary.dao;

import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.model.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookDao {

    public List<Book> searchBooks(String keyword, String category, boolean onlyAvailable, Long currentUserId) throws SQLException {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT b.id, b.isbn, b.title, b.author, b.category, b.publisher, b.publish_year, ")
           .append("b.shelf_location, b.description, b.created_at, ")
           .append("COUNT(bc.id) AS total_copies, ")
           .append("COALESCE(SUM(CASE WHEN bc.status = 'AVAILABLE' THEN 1 ELSE 0 END), 0) AS available_copies, ")
           .append("COALESCE(SUM(CASE WHEN bc.status = 'RESERVED' AND bc.reserved_for_user_id = ? ")
           .append("AND (bc.reserved_until IS NULL OR bc.reserved_until >= NOW()) THEN 1 ELSE 0 END), 0) AS reserved_for_user, ")
           .append("(SELECT w.id FROM waitlist w WHERE w.book_id = b.id AND w.user_id = ? AND w.status = 'WAITING' ")
           .append("ORDER BY w.requested_at ASC LIMIT 1) AS current_user_waitlist_id, ")
           .append("EXISTS (SELECT 1 FROM loans l JOIN book_copies bc2 ON bc2.id = l.copy_id ")
           .append("WHERE bc2.book_id = b.id AND l.user_id = ? AND l.status IN ('ACTIVE', 'OVERDUE')) AS loaned_by_current_user ")
           .append("FROM books b ")
           .append("LEFT JOIN book_copies bc ON bc.book_id = b.id ")
           .append("WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        long uid = currentUserId != null ? currentUserId : -1L;
        params.add(uid);
        params.add(uid);
        params.add(uid);

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(b.title) LIKE ? OR LOWER(b.author) LIKE ? OR LOWER(b.isbn) LIKE ? OR LOWER(b.category) LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        if (category != null && !category.isBlank() && !"Tümü".equals(category)) {
            sql.append("AND b.category = ? ");
            params.add(category.trim());
        }

        sql.append("GROUP BY b.id, b.isbn, b.title, b.author, b.category, b.publisher, b.publish_year, ")
           .append("b.shelf_location, b.description, b.created_at ");

        if (onlyAvailable) {
            sql.append("HAVING available_copies > 0 OR reserved_for_user > 0 ");
        }

        sql.append("ORDER BY b.title ASC");

        List<Book> books = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(mapRow(rs));
                }
            }
        }
        return books;
    }

    public List<String> findAllCategories() throws SQLException {
        String sql = "SELECT DISTINCT category FROM books ORDER BY category ASC";
        List<String> categories = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString("category"));
            }
        }
        return categories;
    }

    public Optional<Book> findById(long id) throws SQLException {
        String sql = "SELECT b.id, b.isbn, b.title, b.author, b.category, b.publisher, b.publish_year, "
                + "b.shelf_location, b.description, b.created_at, "
                + "COUNT(bc.id) AS total_copies, "
                + "COALESCE(SUM(CASE WHEN bc.status = 'AVAILABLE' THEN 1 ELSE 0 END), 0) AS available_copies, "
                + "0 AS reserved_for_user, "
                + "NULL AS current_user_waitlist_id, "
                + "0 AS loaned_by_current_user "
                + "FROM books b LEFT JOIN book_copies bc ON bc.book_id = b.id "
                + "WHERE b.id = ? "
                + "GROUP BY b.id, b.isbn, b.title, b.author, b.category, b.publisher, b.publish_year, "
                + "b.shelf_location, b.description, b.created_at";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public boolean existsByIsbn(String isbn, Long excludeBookId) throws SQLException {
        String sql = excludeBookId == null
                ? "SELECT 1 FROM books WHERE isbn = ?"
                : "SELECT 1 FROM books WHERE isbn = ? AND id <> ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            if (excludeBookId != null) {
                ps.setLong(2, excludeBookId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long insert(Book book) throws SQLException {
        String sql = "INSERT INTO books (isbn, title, author, category, publisher, publish_year, shelf_location, description) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getPublisher());
            if (book.getPublishYear() != null) {
                ps.setInt(6, book.getPublishYear());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.setString(7, book.getShelfLocation());
            ps.setString(8, book.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    book.setId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Kitap kaydı oluşturulamadı.");
    }

    public void update(Book book) throws SQLException {
        String sql = "UPDATE books SET isbn = ?, title = ?, author = ?, category = ?, publisher = ?, "
                + "publish_year = ?, shelf_location = ?, description = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getPublisher());
            if (book.getPublishYear() != null) {
                ps.setInt(6, book.getPublishYear());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.setString(7, book.getShelfLocation());
            ps.setString(8, book.getDescription());
            ps.setLong(9, book.getId());
            ps.executeUpdate();
        }
    }

    public void delete(long bookId) throws SQLException {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            ps.executeUpdate();
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.setId(rs.getLong("id"));
        b.setIsbn(rs.getString("isbn"));
        b.setTitle(rs.getString("title"));
        b.setAuthor(rs.getString("author"));
        b.setCategory(rs.getString("category"));
        b.setPublisher(rs.getString("publisher"));
        int year = rs.getInt("publish_year");
        b.setPublishYear(rs.wasNull() ? null : year);
        b.setShelfLocation(rs.getString("shelf_location"));
        b.setDescription(rs.getString("description"));
        Timestamp created = rs.getTimestamp("created_at");
        b.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        b.setTotalCopies(rs.getInt("total_copies"));
        b.setAvailableCopies(rs.getInt("available_copies"));
        b.setReservedForCurrentUser(rs.getInt("reserved_for_user") > 0);
        b.setCurrentUserWaitlistId(DatabaseManager.getNullableLong(rs, "current_user_waitlist_id"));
        b.setLoanedByCurrentUser(rs.getInt("loaned_by_current_user") > 0);
        return b;
    }
}
