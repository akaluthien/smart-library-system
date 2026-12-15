package com.smartlibrary.service;

import com.smartlibrary.dao.UserDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.UserRole;
import com.smartlibrary.util.PasswordUtil;

import java.sql.SQLException;
import java.util.List;

/**
 * Yönetici paneli üzerinden üye listeleme, aktif/pasif yapma, rol değiştirme ve şifre sıfırlama işlemleri.
 */
public class UserService {

    private static final String ADMIN_MSG = "Üye yönetimi için yönetici yetkisi gereklidir.";
    private final UserDao userDao = new UserDao();

    public List<User> getAllUsers(String keyword) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        try {
            return userDao.searchAll(keyword);
        } catch (SQLException e) {
            throw new LibraryException("Üyeler listelenemedi: " + e.getMessage(), e);
        }
    }

    public boolean toggleUserActive(long userId) {
        User admin = ServiceSupport.requireAdmin(ADMIN_MSG);
        if (admin.getId() == userId) {
            throw new LibraryException("Kendi hesabınızı pasif duruma alamazsınız.");
        }
        try {
            User target = userDao.findById(userId)
                    .orElseThrow(() -> new LibraryException("Kullanıcı bulunamadı."));
            boolean nextState = !target.isActive();
            userDao.updateActiveStatus(userId, nextState);
            return nextState;
        } catch (SQLException e) {
            throw new LibraryException("Kullanıcı durumu güncellenemedi: " + e.getMessage(), e);
        }
    }

    public UserRole toggleUserRole(long userId) {
        User admin = ServiceSupport.requireAdmin(ADMIN_MSG);
        if (admin.getId() == userId) {
            throw new LibraryException("Kendi yönetici rolünüzü değiştiremezsiniz.");
        }
        try {
            User target = userDao.findById(userId)
                    .orElseThrow(() -> new LibraryException("Kullanıcı bulunamadı."));
            UserRole nextRole = (target.getRole() == UserRole.ADMIN) ? UserRole.MEMBER : UserRole.ADMIN;
            userDao.updateRole(userId, nextRole);
            return nextRole;
        } catch (SQLException e) {
            throw new LibraryException("Kullanıcı rolü güncellenemedi: " + e.getMessage(), e);
        }
    }

    public void resetUserPassword(long userId, String newPassword) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        if (newPassword == null || newPassword.length() < 6) {
            throw new LibraryException("Yeni şifre en az 6 karakter olmalıdır.");
        }
        try {
            userDao.findById(userId)
                    .orElseThrow(() -> new LibraryException("Kullanıcı bulunamadı."));
            userDao.updatePasswordHash(userId, PasswordUtil.hashPassword(newPassword));
        } catch (SQLException e) {
            throw new LibraryException("Şifre sıfırlanamadı: " + e.getMessage(), e);
        }
    }
}
