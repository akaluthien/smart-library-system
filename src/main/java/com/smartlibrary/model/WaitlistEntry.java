package com.smartlibrary.model;

import com.smartlibrary.model.enums.WaitlistStatus;

import java.time.LocalDateTime;

public class WaitlistEntry {
    private long id;
    private long bookId;
    private long userId;
    private LocalDateTime requestedAt;
    private WaitlistStatus status;
    private Long assignedCopyId;
    private LocalDateTime notifiedAt;

    private String bookTitle;
    private String bookAuthor;
    private String userName;
    private int queuePosition;
    private String assignedBarcode;
    private LocalDateTime reservedUntil;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBookId() {
        return bookId;
    }

    public void setBookId(long bookId) {
        this.bookId = bookId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public WaitlistStatus getStatus() {
        return status;
    }

    public void setStatus(WaitlistStatus status) {
        this.status = status;
    }

    public Long getAssignedCopyId() {
        return assignedCopyId;
    }

    public void setAssignedCopyId(Long assignedCopyId) {
        this.assignedCopyId = assignedCopyId;
    }

    public LocalDateTime getNotifiedAt() {
        return notifiedAt;
    }

    public void setNotifiedAt(LocalDateTime notifiedAt) {
        this.notifiedAt = notifiedAt;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public String getBookAuthor() {
        return bookAuthor;
    }

    public void setBookAuthor(String bookAuthor) {
        this.bookAuthor = bookAuthor;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public int getQueuePosition() {
        return queuePosition;
    }

    public void setQueuePosition(int queuePosition) {
        this.queuePosition = queuePosition;
    }

    public String getAssignedBarcode() {
        return assignedBarcode;
    }

    public void setAssignedBarcode(String assignedBarcode) {
        this.assignedBarcode = assignedBarcode;
    }

    public LocalDateTime getReservedUntil() {
        return reservedUntil;
    }

    public void setReservedUntil(LocalDateTime reservedUntil) {
        this.reservedUntil = reservedUntil;
    }
}
