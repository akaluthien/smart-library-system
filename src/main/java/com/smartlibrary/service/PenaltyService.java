package com.smartlibrary.service;

import com.smartlibrary.config.AppConfig;
import com.smartlibrary.dao.PenaltyDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.Penalty;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.PenaltyStatus;

import java.sql.SQLException;
import java.util.List;

public class PenaltyService {

    private static final String ADMIN_MSG = "Bu işlem için yönetici yetkisi gereklidir.";
    private final PenaltyDao penaltyDao = new PenaltyDao();

    public void syncOverduePenalties() {
        ServiceSupport.inTransactionVoid(
                conn -> penaltyDao.syncOverdueLoansAndPenalties(conn, AppConfig.getDailyPenaltyRate()),
                "Gecikme cezaları güncellenirken hata oluştu");
    }

    public void markPenaltyPaid(long penaltyId, long adminId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        ServiceSupport.inTransactionVoid(conn -> {
            PenaltyDao.PenaltyLoanInfo info = penaltyDao.findPenaltyInfoForUpdate(conn, penaltyId)
                    .orElseThrow(() -> new LibraryException("Ceza kaydı bulunamadı."));
            if (info.penaltyStatus != PenaltyStatus.UNPAID) {
                throw new LibraryException("Bu ceza zaten kapatılmış (" + info.penaltyStatus.getLabel() + ").");
            }
            if (info.loanStatus != LoanStatus.RETURNED) {
                throw new LibraryException("Kitap iade edilmeden gecikme cezası tahsil edilemez. Önce kitabın iadesini onaylayın.");
            }
            if (penaltyDao.markAsPaid(conn, penaltyId, adminId) == 0) {
                throw new LibraryException("Ceza tahsilatı kaydedilemedi.");
            }
        }, "Ceza tahsilatı kaydedilemedi");
    }

    public void waivePenalty(long penaltyId, long adminId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        ServiceSupport.inTransactionVoid(conn -> {
            PenaltyDao.PenaltyLoanInfo info = penaltyDao.findPenaltyInfoForUpdate(conn, penaltyId)
                    .orElseThrow(() -> new LibraryException("Ceza kaydı bulunamadı."));
            if (info.penaltyStatus != PenaltyStatus.UNPAID) {
                throw new LibraryException("Bu ceza zaten kapatılmış (" + info.penaltyStatus.getLabel() + ").");
            }
            if (info.loanStatus != LoanStatus.RETURNED) {
                throw new LibraryException("Kitap iade edilmeden gecikme cezası affedilemez. Önce kitabın iadesini onaylayın.");
            }
            if (penaltyDao.markAsWaived(conn, penaltyId, adminId) == 0) {
                throw new LibraryException("Ceza affedilemedi.");
            }
        }, "Ceza affedilirken veritabanı hatası");
    }

    public List<Penalty> getUserPenalties(long userId) {
        try {
            syncOverduePenalties();
            return penaltyDao.findByUserId(userId);
        } catch (SQLException e) {
            throw new LibraryException("Cezalar yüklenemedi: " + e.getMessage(), e);
        }
    }

    public List<Penalty> getAllPenalties(PenaltyStatus statusFilter) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        try {
            syncOverduePenalties();
            return penaltyDao.findAll(statusFilter);
        } catch (SQLException e) {
            throw new LibraryException("Tüm cezalar yüklenemedi: " + e.getMessage(), e);
        }
    }
}
