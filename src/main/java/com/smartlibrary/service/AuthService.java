package com.smartlibrary.service;

import com.smartlibrary.dao.UserDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.User;
import com.smartlibrary.model.enums.UserRole;
import com.smartlibrary.util.PasswordUtil;
import com.smartlibrary.util.SessionManager;
import com.smartlibrary.util.ValidationUtil;

import java.sql.SQLException;
import java.util.UUID;

public class AuthService {

    private final UserDao userDao = new UserDao();

    public User login(String email, String rawPassword) {
        String cleanEmail = ValidationUtil.safeTrim(email).toLowerCase();
        if (cleanEmail.isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            throw new LibraryException("E-posta ve şifre alanları zorunludur.");
        }

        try {
            User user = userDao.findByEmail(cleanEmail)
                    .orElseThrow(() -> new LibraryException("E-posta veya şifre hatalı."));

            if (!user.isActive()) {
                throw new LibraryException("Hesabınız pasif durumdadır. Lütfen yönetici ile iletişime geçin.");
            }
            if (!PasswordUtil.verifyPassword(rawPassword, user.getPasswordHash())) {
                throw new LibraryException("E-posta veya şifre hatalı.");
            }

            SessionManager.getInstance().login(user);
            return user;
        } catch (SQLException e) {
            throw new LibraryException("Giriş sırasında veritabanı hatası oluştu: " + e.getMessage(), e);
        }
    }

    public User register(String fullName, String email, String password, String confirmPassword,
                         String memberNo, String phone) {
        String cleanName = ValidationUtil.safeTrim(fullName);
        String cleanEmail = ValidationUtil.safeTrim(email).toLowerCase();
        String cleanMemberNo = ValidationUtil.safeTrim(memberNo);
        String cleanPhone = ValidationUtil.safeTrim(phone);

        if (cleanName.length() < 3) {
            throw new LibraryException("Ad Soyad en az 3 karakter olmalıdır.");
        }
        ValidationUtil.requireMaxLength(cleanName, 120, "Ad Soyad");

        if (!ValidationUtil.isValidEmail(cleanEmail)) {
            throw new LibraryException("Geçerli bir e-posta adresi giriniz.");
        }
        ValidationUtil.requireMaxLength(cleanEmail, 150, "E-posta");
        ValidationUtil.requireMaxLength(cleanMemberNo, 40, "Üye/Öğrenci No");
        ValidationUtil.requireMaxLength(cleanPhone, 30, "Telefon");

        if (password == null || password.length() < 6) {
            throw new LibraryException("Şifre en az 6 karakter olmalıdır.");
        }
        if (!password.equals(confirmPassword)) {
            throw new LibraryException("Şifre ve şifre tekrarı birbiriyle eşleşmiyor.");
        }

        try {
            if (userDao.existsByEmail(cleanEmail)) {
                throw new LibraryException("Bu e-posta adresi ile kayıtlı bir kullanıcı zaten mevcut.");
            }
            if (cleanMemberNo.isEmpty()) {
                cleanMemberNo = "UYE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            } else if (userDao.existsByMemberNo(cleanMemberNo)) {
                throw new LibraryException("Bu üye/öğrenci numarası sistemde zaten kayıtlı.");
            }

            User user = new User();
            user.setFullName(cleanName);
            user.setEmail(cleanEmail);
            user.setPasswordHash(PasswordUtil.hashPassword(password));
            user.setRole(UserRole.MEMBER);
            user.setMemberNo(cleanMemberNo);
            user.setPhone(cleanPhone);
            user.setActive(true);

            userDao.insert(user);
            return user;
        } catch (SQLException e) {
            throw new LibraryException("Kayıt sırasında veritabanı hatası oluştu: " + e.getMessage(), e);
        }
    }
}
