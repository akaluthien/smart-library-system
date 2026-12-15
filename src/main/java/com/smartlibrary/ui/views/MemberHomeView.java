package com.smartlibrary.ui.views;

import com.smartlibrary.model.Loan;
import com.smartlibrary.model.Penalty;
import com.smartlibrary.model.User;
import com.smartlibrary.model.WaitlistEntry;
import com.smartlibrary.model.WorkspaceBooking;
import com.smartlibrary.model.enums.BookingStatus;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.PenaltyStatus;
import com.smartlibrary.model.enums.WaitlistStatus;
import com.smartlibrary.service.LoanService;
import com.smartlibrary.service.PenaltyService;
import com.smartlibrary.service.WorkspaceService;
import com.smartlibrary.ui.components.IconFactory;
import com.smartlibrary.ui.components.StatCard;
import com.smartlibrary.ui.components.UiHelper;
import com.smartlibrary.util.AlertUtil;
import com.smartlibrary.util.AsyncTaskUtil;
import com.smartlibrary.util.SessionManager;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;

public class MemberHomeView extends VBox {

    public MemberHomeView(LoanService loanService, PenaltyService penaltyService,
                          WorkspaceService workspaceService, Consumer<String> navigator) {
        setSpacing(18);
        User user = SessionManager.getInstance().getCurrentUser();
        String fullName = user != null ? user.getFullName() : "Üye";
        String memberNo = user != null && user.getMemberNo() != null ? user.getMemberNo() : "-";

        HBox banner = new HBox(16);
        banner.getStyleClass().add("hero-banner");
        banner.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = UiHelper.createAvatar(fullName, 52);
        avatar.setStyle("-fx-background-color: rgba(255,255,255,0.18); -fx-border-color: rgba(255,255,255,0.32); -fx-border-radius: 999; -fx-background-radius: 999;");

        VBox bannerText = new VBox(4);
        Label title = new Label("Hoş Geldiniz, " + fullName);
        title.getStyleClass().add("hero-banner-title");
        Label sub = new Label("Üye No: " + memberNo
                + "  •  Kütüphane kataloğunu keşfedebilir, ödünçlerinizi ve çalışma alanı randevularınızı yönetebilirsiniz.");
        sub.getStyleClass().add("hero-banner-sub");
        sub.setWrapText(true);
        bannerText.getChildren().addAll(title, sub);
        HBox.setHgrow(bannerText, Priority.ALWAYS);

        banner.getChildren().addAll(avatar, bannerText);

        StatCard activeLoansCard = new StatCard("Aktif Ödünçlerim", "0", "Yükleniyor...", "#1E4D3B", IconFactory.Icon.BOOK);
        StatCard penaltyCard = new StatCard("Ödenmemiş Ceza", "0,00 TL", "Yükleniyor...", "#C44536", IconFactory.Icon.RECEIPT);
        StatCard bookingCard = new StatCard("Aktif Masa Randevum", "0", "Yükleniyor...", "#1E6B4B", IconFactory.Icon.DESK);
        StatCard waitlistCard = new StatCard("Bekleme Listem", "0", "Yükleniyor...", "#C67D30", IconFactory.Icon.BOOKMARK);

        HBox cardsRow = new HBox(14, activeLoansCard, penaltyCard, bookingCard, waitlistCard);

        if (user != null) {
            long userId = user.getId();
            AsyncTaskUtil.runAsync(
                    () -> new HomeSummary(
                            loanService.getUserLoans(userId),
                            penaltyService.getUserPenalties(userId),
                            workspaceService.getUserBookings(userId),
                            loanService.getUserWaitlist(userId)
                    ),
                    summary -> {
                        long activeLoans = summary.loans.stream()
                                .filter(l -> l.getStatus() == LoanStatus.ACTIVE || l.getStatus() == LoanStatus.OVERDUE)
                                .count();
                        long overdueLoans = summary.loans.stream().filter(l -> l.getStatus() == LoanStatus.OVERDUE).count();
                        activeLoansCard.update(String.valueOf(activeLoans),
                                overdueLoans > 0 ? overdueLoans + " gecikmiş kitap mevcut" : "Gecikmiş kitabınız yok");

                        BigDecimal unpaidTotal = summary.penalties.stream()
                                .filter(p -> p.getStatus() == PenaltyStatus.UNPAID)
                                .map(Penalty::getAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                        long unpaidCount = summary.penalties.stream().filter(p -> p.getStatus() == PenaltyStatus.UNPAID).count();
                        penaltyCard.update(String.format("%.2f TL", unpaidTotal), unpaidCount + " adet ödenmemiş kayıt");

                        long activeBookings = summary.bookings.stream()
                                .filter(b -> b.getStatus() == BookingStatus.BOOKED || b.getStatus() == BookingStatus.CHECKED_IN)
                                .count();
                        bookingCard.update(String.valueOf(activeBookings), "Yaklaşan / aktif çalışma oturumu");

                        long activeWait = summary.waitlist.stream()
                                .filter(w -> w.getStatus() == WaitlistStatus.WAITING || w.getStatus() == WaitlistStatus.NOTIFIED)
                                .count();
                        long notified = summary.waitlist.stream().filter(w -> w.getStatus() == WaitlistStatus.NOTIFIED).count();
                        waitlistCard.update(String.valueOf(activeWait),
                                notified > 0 ? notified + " kitabınız sizin için ayrıldı!" : "Aktif sıra takibi");
                    },
                    ex -> AlertUtil.showError("Özet Yüklenemedi", ex.getMessage())
            );
        }

        Label quickHeading = new Label("Hızlı İşlemler");
        quickHeading.getStyleClass().add("card-title");

        HBox quickRow = new HBox(14,
                quickActionCard(IconFactory.Icon.BOOK, "Kitap Kataloğunda Ara",
                        "Müsait kitapları görsel kartlar halinde inceleyin ve tek tıkla ödünç alın.",
                        () -> navigator.accept("catalog")),
                quickActionCard(IconFactory.Icon.DESK, "Çalışma Masası / Oda Ayırt",
                        "Kat haritası üzerinden prizli, sessiz masa veya grup odası seçin.",
                        () -> navigator.accept("workspaces")),
                quickActionCard(IconFactory.Icon.BOOKMARK, "Ödünçlerim & Bekleme Listem",
                        "İade tarihlerinizi takip edin veya ayrılan kitabınızı teslim alın.",
                        () -> navigator.accept("myloans"))
        );

        getChildren().addAll(banner, cardsRow, quickHeading, quickRow);
    }

    private VBox quickActionCard(IconFactory.Icon icon, String title, String desc, Runnable onClick) {
        VBox card = new VBox(10);
        card.getStyleClass().add("quick-action-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);

        Region glyph = IconFactory.create(icon, 18, "icon-accent");
        StackPane iconBadge = new StackPane(glyph);
        iconBadge.getStyleClass().add("stat-icon-box");
        iconBadge.setMinSize(38, 38);
        iconBadge.setPrefSize(38, 38);
        iconBadge.setMaxSize(38, 38);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("quick-action-title");

        Label descLbl = new Label(desc);
        descLbl.getStyleClass().add("quick-action-desc");
        descLbl.setWrapText(true);

        card.getChildren().addAll(iconBadge, titleLbl, descLbl);
        card.setOnMouseClicked(e -> onClick.run());
        return card;
    }

    private record HomeSummary(
            List<Loan> loans,
            List<Penalty> penalties,
            List<WorkspaceBooking> bookings,
            List<WaitlistEntry> waitlist
    ) {
    }
}
