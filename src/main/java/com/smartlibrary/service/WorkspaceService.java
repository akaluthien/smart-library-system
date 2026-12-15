package com.smartlibrary.service;

import com.smartlibrary.config.AppConfig;
import com.smartlibrary.config.DatabaseManager;
import com.smartlibrary.dao.BookingDao;
import com.smartlibrary.dao.WorkspaceDao;
import com.smartlibrary.exception.BookingConflictException;
import com.smartlibrary.exception.LibraryException;
import com.smartlibrary.exception.UnauthorizedException;
import com.smartlibrary.model.User;
import com.smartlibrary.model.Workspace;
import com.smartlibrary.model.WorkspaceBooking;
import com.smartlibrary.model.enums.BookingStatus;
import com.smartlibrary.model.enums.UserRole;
import com.smartlibrary.model.enums.WorkspaceStatus;
import com.smartlibrary.model.enums.WorkspaceType;
import com.smartlibrary.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class WorkspaceService {

    private static final String ADMIN_MSG = "Bu işlem için yönetici yetkisi gereklidir.";

    private final WorkspaceDao workspaceDao = new WorkspaceDao();
    private final BookingDao bookingDao = new BookingDao();

    public List<Workspace> getAvailableWorkspaces(LocalDate date, LocalTime startTime, LocalTime endTime, WorkspaceType type) {
        validateTimeSlot(date, startTime, endTime);
        processNoShows();
        try {
            return workspaceDao.findAvailableForSlot(date, startTime, endTime, type);
        } catch (SQLException e) {
            throw new LibraryException("Müsait çalışma alanları sorgulanamadı: " + e.getMessage(), e);
        }
    }

    public long createBooking(long userId, long workspaceId, LocalDate date,
                              LocalTime startTime, LocalTime endTime, String notes) {
        validateTimeSlot(date, startTime, endTime);
        String cleanNotes = notes != null ? notes.trim() : null;
        ValidationUtil.requireMaxLength(cleanNotes, 255, "Randevu notu");

        return ServiceSupport.inTransaction(conn -> {
            LocalDateTime dbNow = DatabaseManager.getCurrentDbTime(conn);
            if (LocalDateTime.of(date, startTime).isBefore(dbNow)) {
                throw new LibraryException("Başlangıç saati geçmiş bir zaman aralığı için randevu oluşturulamaz.");
            }

            bookingDao.markExpiredNoShows(conn, AppConfig.getNoShowGraceMinutes());
            bookingDao.markCompletedBookings(conn);

            WorkspaceStatus wsStatus = workspaceDao.findStatusForUpdate(conn, workspaceId)
                    .orElseThrow(() -> new LibraryException("Seçilen çalışma alanı bulunamadı."));

            if (wsStatus != WorkspaceStatus.ACTIVE) {
                throw new LibraryException("Bu çalışma alanı şu anda bakımda olduğu için rezerve edilemez.");
            }

            if (bookingDao.hasOverlappingBookingForUpdate(conn, workspaceId, date, startTime, endTime)) {
                throw new BookingConflictException(
                        "Seçilen tarih ve saat aralığında bu alan için çakışan aktif bir randevu bulunmaktadır.");
            }

            if (bookingDao.hasUserOverlappingBooking(conn, userId, date, startTime, endTime)) {
                throw new BookingConflictException(
                        "Aynı tarih ve saat aralığında zaten başka bir çalışma alanı randevunuz var.");
            }

            return bookingDao.insert(conn, workspaceId, userId, date, startTime, endTime, cleanNotes);
        }, "Randevu oluşturulurken veritabanı hatası");
    }

    public void checkIn(long bookingId, User actor) {
        if (actor == null) {
            throw new UnauthorizedException("Oturum bilgisi bulunamadı.");
        }
        processNoShows();

        ServiceSupport.inTransactionVoid(conn -> {
            WorkspaceBooking booking = bookingDao.findByIdForUpdate(conn, bookingId)
                    .orElseThrow(() -> new LibraryException("Randevu kaydı bulunamadı."));

            if (booking.getUserId() != actor.getId() && actor.getRole() != UserRole.ADMIN) {
                throw new UnauthorizedException("Yalnızca kendi randevunuza check-in yapabilirsiniz.");
            }
            if (booking.getStatus() != BookingStatus.BOOKED) {
                throw new LibraryException("Bu randevu şu an check-in yapılamaz durumda: " + booking.getStatus().getLabel());
            }

            LocalDateTime dbNow = DatabaseManager.getCurrentDbTime(conn);
            LocalDateTime start = LocalDateTime.of(booking.getBookingDate(), booking.getStartTime());
            LocalDateTime end = LocalDateTime.of(booking.getBookingDate(), booking.getEndTime());
            int graceMinutes = AppConfig.getNoShowGraceMinutes();

            if (dbNow.isBefore(start.minusMinutes(15))) {
                throw new LibraryException("Check-in işlemi randevu saatinden en erken 15 dakika önce yapılabilir.");
            }
            if (dbNow.isAfter(end) || dbNow.isAfter(start.plusMinutes(graceMinutes))) {
                bookingDao.updateStatus(conn, bookingId, BookingStatus.NO_SHOW, false);
                throw new LibraryException("Randevu başlangıcından " + graceMinutes
                        + " dakika geçtiği için randevu 'Gelmedi' olarak güncellendi.");
            }

            bookingDao.updateStatus(conn, bookingId, BookingStatus.CHECKED_IN, true);
        }, "Check-in sırasında veritabanı hatası");
    }

    public void cancelBooking(long bookingId, User actor) {
        if (actor == null) {
            throw new UnauthorizedException("Oturum bilgisi bulunamadı.");
        }
        ServiceSupport.inTransactionVoid(conn -> {
            WorkspaceBooking booking = bookingDao.findByIdForUpdate(conn, bookingId)
                    .orElseThrow(() -> new LibraryException("Randevu kaydı bulunamadı."));

            if (booking.getUserId() != actor.getId() && actor.getRole() != UserRole.ADMIN) {
                throw new UnauthorizedException("Başka bir üyeye ait randevuyu iptal edemezsiniz.");
            }
            if (booking.getStatus() != BookingStatus.BOOKED) {
                throw new LibraryException("Yalnızca rezerve durumundaki randevular iptal edilebilir.");
            }

            bookingDao.updateStatus(conn, bookingId, BookingStatus.CANCELLED, false);
        }, "Randevu iptali sırasında hata oluştu");
    }

    public int processNoShows() {
        return ServiceSupport.inTransaction(conn -> {
            int noShowCount = bookingDao.markExpiredNoShows(conn, AppConfig.getNoShowGraceMinutes());
            bookingDao.markCompletedBookings(conn);
            return noShowCount;
        }, "Gelmedi kontrolü sırasında veritabanı hatası");
    }

    public List<WorkspaceBooking> getUserBookings(long userId) {
        processNoShows();
        try {
            return bookingDao.findByUserId(userId);
        } catch (SQLException e) {
            throw new LibraryException("Randevularınız yüklenemedi: " + e.getMessage(), e);
        }
    }

    public List<Workspace> getAllWorkspaces() {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        try {
            return workspaceDao.findAll();
        } catch (SQLException e) {
            throw new LibraryException("Çalışma alanları listelenemedi: " + e.getMessage(), e);
        }
    }

    public long addWorkspace(Workspace ws) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        validateWorkspace(ws);
        try {
            if (workspaceDao.existsByCode(ws.getCode().trim(), null)) {
                throw new LibraryException("Bu alan kodu zaten kayıtlı: " + ws.getCode());
            }
            return workspaceDao.insert(ws);
        } catch (SQLException e) {
            throw new LibraryException("Çalışma alanı eklenemedi: " + e.getMessage(), e);
        }
    }

    public void updateWorkspace(Workspace ws) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        validateWorkspace(ws);
        try {
            if (workspaceDao.existsByCode(ws.getCode().trim(), ws.getId())) {
                throw new LibraryException("Bu alan kodu başka bir çalışma alanına ait.");
            }
            workspaceDao.update(ws);
        } catch (SQLException e) {
            throw new LibraryException("Çalışma alanı güncellenemedi: " + e.getMessage(), e);
        }
    }

    public int getBookedBookingsCountForWorkspace(long workspaceId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        return ServiceSupport.inTransaction(
                conn -> bookingDao.countBookedBookingsForWorkspace(conn, workspaceId),
                "Randevu sayısı sorgulanamadı");
    }

    public int toggleWorkspaceMaintenance(long workspaceId, WorkspaceStatus currentStatus) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        WorkspaceStatus next = (currentStatus == WorkspaceStatus.ACTIVE)
                ? WorkspaceStatus.MAINTENANCE
                : WorkspaceStatus.ACTIVE;

        return ServiceSupport.inTransaction(conn -> {
            workspaceDao.findStatusForUpdate(conn, workspaceId)
                    .orElseThrow(() -> new LibraryException("Çalışma alanı bulunamadı."));

            int cancelledCount = 0;
            if (next == WorkspaceStatus.MAINTENANCE) {
                if (bookingDao.countCheckedInBookingsForWorkspace(conn, workspaceId) > 0) {
                    throw new LibraryException("Bu alanda şu an check-in yapmış aktif kullanıcı bulunduğu için bakıma alınamaz.");
                }
                cancelledCount = bookingDao.cancelBookedForWorkspace(conn, workspaceId);
            }
            workspaceDao.updateStatus(conn, workspaceId, next);
            return cancelledCount;
        }, "Çalışma alanı durumu değiştirilemedi");
    }

    public void deleteWorkspace(long workspaceId) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        ServiceSupport.inTransactionVoid(conn -> {
            workspaceDao.findStatusForUpdate(conn, workspaceId)
                    .orElseThrow(() -> new LibraryException("Çalışma alanı bulunamadı."));
            if (bookingDao.countActiveBookingsForWorkspace(conn, workspaceId) > 0) {
                throw new LibraryException("Aktif veya yaklaşan randevusu olan çalışma alanı silinemez.");
            }
            workspaceDao.delete(conn, workspaceId);
        }, "Çalışma alanı silinemedi");
    }

    public List<WorkspaceBooking> getAllBookings(BookingStatus statusFilter, LocalDate dateFilter) {
        ServiceSupport.requireAdmin(ADMIN_MSG);
        processNoShows();
        try {
            return bookingDao.findAll(statusFilter, dateFilter);
        } catch (SQLException e) {
            throw new LibraryException("Tüm randevular yüklenemedi: " + e.getMessage(), e);
        }
    }

    private void validateTimeSlot(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (date == null || startTime == null || endTime == null) {
            throw new LibraryException("Tarih, başlangıç saati ve bitiş saati seçilmelidir.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new LibraryException("Bitiş saati başlangıç saatinden sonra olmalıdır.");
        }
    }

    private void validateWorkspace(Workspace ws) {
        if (ws == null) {
            throw new LibraryException("Çalışma alanı bilgisi eksik.");
        }
        ValidationUtil.requireNotBlank(ws.getCode(), "Alan kodu");
        ValidationUtil.requireMaxLength(ws.getCode(), 20, "Alan kodu");

        ValidationUtil.requireNotBlank(ws.getName(), "Alan adı");
        ValidationUtil.requireMaxLength(ws.getName(), 100, "Alan adı");

        if (ws.getType() == null) {
            throw new LibraryException("Alan tipi seçilmelidir.");
        }
        ValidationUtil.requireNotBlank(ws.getFloor(), "Kat/konum bilgisi");
        ValidationUtil.requireMaxLength(ws.getFloor(), 30, "Kat/konum bilgisi");

        if (ws.getCapacity() <= 0) {
            throw new LibraryException("Kapasite en az 1 olmalıdır.");
        }
        ValidationUtil.requireMaxLength(ws.getDescription(), 255, "Açıklama");
        if (ws.getStatus() == null) {
            ws.setStatus(WorkspaceStatus.ACTIVE);
        }
    }
}
