package com.smartlibrary.util;

import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {

    @AfterEach
    void cleanup() {
        SessionManager.getInstance().logout();
    }

    @Test
    void sessionLifecycle_tracksLoggedInAndAdminState() {
        SessionManager sm = SessionManager.getInstance();
        sm.logout();
        assertFalse(sm.isLoggedIn());
        assertFalse(sm.isAdmin());
        assertNull(sm.getCurrentUser());

        User member = new User();
        member.setId(2L);
        member.setRole(UserRole.MEMBER);
        sm.login(member);
        assertTrue(sm.isLoggedIn());
        assertFalse(sm.isAdmin());
        assertEquals(member, sm.getCurrentUser());

        User admin = new User();
        admin.setId(1L);
        admin.setRole(UserRole.ADMIN);
        sm.login(admin);
        assertTrue(sm.isLoggedIn());
        assertTrue(sm.isAdmin());

        sm.logout();
        assertFalse(sm.isLoggedIn());
        assertFalse(sm.isAdmin());
    }
}
