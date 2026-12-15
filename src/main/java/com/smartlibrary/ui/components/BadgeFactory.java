package com.smartlibrary.ui.components;

import com.smartlibrary.model.enums.BookingStatus;
import com.smartlibrary.model.enums.CopyStatus;
import com.smartlibrary.model.enums.LoanStatus;
import com.smartlibrary.model.enums.PenaltyStatus;
import com.smartlibrary.model.enums.UserRole;
import com.smartlibrary.model.enums.WaitlistStatus;
import com.smartlibrary.model.enums.WorkspaceStatus;
import javafx.scene.control.Label;

public final class BadgeFactory {

    private BadgeFactory() {
    }

    public static Label create(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().addAll("badge", styleClass);
        return label;
    }

    public static Label forCopyStatus(CopyStatus status) {
        if (status == null) {
            return create("-", "badge-neutral");
        }
        return switch (status) {
            case AVAILABLE -> create(status.getLabel(), "badge-success");
            case LOANED -> create(status.getLabel(), "badge-info");
            case RESERVED -> create(status.getLabel(), "badge-purple");
            case MAINTENANCE -> create(status.getLabel(), "badge-warning");
            case LOST -> create(status.getLabel(), "badge-danger");
        };
    }

    public static Label forLoanStatus(LoanStatus status) {
        if (status == null) {
            return create("-", "badge-neutral");
        }
        return switch (status) {
            case ACTIVE -> create(status.getLabel(), "badge-info");
            case RETURNED -> create(status.getLabel(), "badge-success");
            case OVERDUE -> create(status.getLabel(), "badge-danger");
        };
    }

    public static Label forWaitlistStatus(WaitlistStatus status) {
        if (status == null) {
            return create("-", "badge-neutral");
        }
        return switch (status) {
            case WAITING -> create(status.getLabel(), "badge-warning");
            case NOTIFIED -> create(status.getLabel(), "badge-purple");
            case FULFILLED -> create(status.getLabel(), "badge-success");
            case CANCELLED, EXPIRED -> create(status.getLabel(), "badge-neutral");
        };
    }

    public static Label forPenaltyStatus(PenaltyStatus status) {
        if (status == null) {
            return create("-", "badge-neutral");
        }
        return switch (status) {
            case UNPAID -> create(status.getLabel(), "badge-danger");
            case PAID -> create(status.getLabel(), "badge-success");
            case WAIVED -> create(status.getLabel(), "badge-neutral");
        };
    }

    public static Label forBookingStatus(BookingStatus status) {
        if (status == null) {
            return create("-", "badge-neutral");
        }
        return switch (status) {
            case BOOKED -> create(status.getLabel(), "badge-info");
            case CHECKED_IN -> create(status.getLabel(), "badge-success");
            case COMPLETED -> create(status.getLabel(), "badge-neutral");
            case CANCELLED -> create(status.getLabel(), "badge-warning");
            case NO_SHOW -> create(status.getLabel(), "badge-danger");
        };
    }

    public static Label forWorkspaceStatus(WorkspaceStatus status) {
        if (status == null) {
            return create("-", "badge-neutral");
        }
        return status == WorkspaceStatus.ACTIVE
                ? create(status.getLabel(), "badge-success")
                : create(status.getLabel(), "badge-warning");
    }

    public static Label forUserRole(UserRole role) {
        if (role == null) {
            return create("-", "badge-neutral");
        }
        return role == UserRole.ADMIN
                ? create(role.getLabel(), "badge-purple")
                : create(role.getLabel(), "badge-info");
    }
}
