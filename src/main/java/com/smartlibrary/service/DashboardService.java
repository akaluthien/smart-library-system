package com.smartlibrary.service;

import com.smartlibrary.dao.DashboardDao;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.model.DashboardStats;

import java.sql.SQLException;

public class DashboardService {

    private final DashboardDao dashboardDao = new DashboardDao();
    private final PenaltyService penaltyService;
    private final WorkspaceService workspaceService;
    private final LoanService loanService;

    public DashboardService(PenaltyService penaltyService,
                            WorkspaceService workspaceService,
                            LoanService loanService) {
        this.penaltyService = penaltyService;
        this.workspaceService = workspaceService;
        this.loanService = loanService;
    }

    public DashboardStats getDashboardStats() {
        ServiceSupport.requireAdmin("Yönetim özeti verileri yalnızca yöneticiler içindir.");
        try {
            penaltyService.syncOverduePenalties();
            workspaceService.processNoShows();
            loanService.processExpiredReservations();
            return dashboardDao.loadDashboardStats();
        } catch (SQLException e) {
            throw new LibraryException("Yönetim özeti istatistikleri yüklenemedi: " + e.getMessage(), e);
        }
    }
}
