package com.smartlibrary.service;

import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.exception.UnauthorizedException;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.User;
import com.smartlibrary.model.Workspace;
import com.smartlibrary.model.enums.UserRole;
import com.smartlibrary.model.enums.WorkspaceType;
import com.smartlibrary.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceValidationTest {

    @AfterEach
    void cleanupSession() {
        SessionManager.getInstance().logout();
    }

    private void loginAs(UserRole role) {
        User u = new User();
        u.setId(role == UserRole.ADMIN ? 1L : 2L);
        u.setRole(role);
        u.setActive(true);
        SessionManager.getInstance().login(u);
    }

    @Test
    void serviceSupport_enforcesLoginAndAdmin() {
        SessionManager.getInstance().logout();
        assertThrows(UnauthorizedException.class, ServiceSupport::requireLoggedIn);
        assertThrows(UnauthorizedException.class, () -> ServiceSupport.requireAdmin("Yetki yok"));

        loginAs(UserRole.MEMBER);
        assertNotNull(ServiceSupport.requireLoggedIn());
        assertThrows(UnauthorizedException.class, () -> ServiceSupport.requireAdmin("Yetki yok"));

        loginAs(UserRole.ADMIN);
        assertNotNull(ServiceSupport.requireAdmin("Yetki yok"));
    }

    @Test
    void authService_registerRejectsInvalidInputsBeforeDb() {
        AuthService auth = new AuthService();

        assertThrows(LibraryException.class,
                () -> auth.register("Ab", "ayse@kutuphane.edu", "123456", "123456", "", ""));
        assertThrows(LibraryException.class,
                () -> auth.register("Ayşe Yılmaz", "@.", "123456", "123456", "", ""));
        assertThrows(LibraryException.class,
                () -> auth.register("Ayşe Yılmaz", "a@b.", "123456", "123456", "", ""));
        assertThrows(LibraryException.class,
                () -> auth.register("Ayşe Yılmaz", "ayse@kutuphane.edu", "123", "123", "", ""));
        assertThrows(LibraryException.class,
                () -> auth.register("Ayşe Yılmaz", "ayse@kutuphane.edu", "123456", "654321", "", ""));
        assertThrows(LibraryException.class,
                () -> auth.register("Ayşe Yılmaz", "ayse@kutuphane.edu", "123456", "123456", "M".repeat(41), ""));
    }

    @Test
    void bookService_enforcesAdminAndValidation() {
        BookService bookService = new BookService();
        Book invalid = new Book();

        loginAs(UserRole.MEMBER);
        assertThrows(UnauthorizedException.class, () -> bookService.addBook(invalid));

        loginAs(UserRole.ADMIN);
        assertThrows(LibraryException.class, () -> bookService.addBook(invalid));

        invalid.setIsbn("1234567890123");
        invalid.setTitle("Clean Code");
        invalid.setAuthor("Robert C. Martin");
        invalid.setCategory("Yazılım");
        invalid.setPublishYear(999);
        assertThrows(LibraryException.class, () -> bookService.addBook(invalid));
    }

    @Test
    void workspaceService_enforcesAdminAndValidation() {
        WorkspaceService wsService = new WorkspaceService();
        Workspace ws = new Workspace();

        loginAs(UserRole.MEMBER);
        assertThrows(UnauthorizedException.class, () -> wsService.addWorkspace(ws));

        loginAs(UserRole.ADMIN);
        ws.setCode("PM-10");
        ws.setName("Masa 10");
        ws.setType(WorkspaceType.POWER_DESK);
        ws.setFloor("1. Kat");
        ws.setCapacity(0);
        assertThrows(LibraryException.class, () -> wsService.addWorkspace(ws));
    }
}
