package com.smartlibrary.util;

import com.smartlibrary.service.LoanService;
import com.smartlibrary.service.PenaltyService;
import com.smartlibrary.service.WorkspaceService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class BackgroundJobManager {

    private static final Logger LOGGER = Logger.getLogger(BackgroundJobManager.class.getName());

    private final ScheduledExecutorService scheduler;
    private final WorkspaceService workspaceService;
    private final PenaltyService penaltyService;
    private final LoanService loanService;
    private volatile boolean started = false;

    public BackgroundJobManager(WorkspaceService workspaceService,
                                PenaltyService penaltyService,
                                LoanService loanService) {
        this.workspaceService = workspaceService;
        this.penaltyService = penaltyService;
        this.loanService = loanService;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "smart-library-maintenance-job");
            t.setDaemon(true);
            return t;
        });
    }

    public synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        scheduler.scheduleAtFixedRate(this::runMaintenanceCycle, 5, 60, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        scheduler.shutdownNow();
        started = false;
    }

    private void runMaintenanceCycle() {
        try {
            workspaceService.processNoShows();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Arka plan No-Show kontrolü başarısız oldu.", e);
        }
        try {
            penaltyService.syncOverduePenalties();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Arka plan gecikme cezası senkronizasyonu başarısız oldu.", e);
        }
        try {
            loanService.processExpiredReservations();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Arka plan rezervasyon süre sonu kontrolü başarısız oldu.", e);
        }
    }
}
