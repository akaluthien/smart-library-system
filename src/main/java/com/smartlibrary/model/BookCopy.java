package com.smartlibrary.model;

import com.smartlibrary.model.enums.CopyStatus;

import java.time.LocalDateTime;

public class BookCopy {
    private long id;
    private long bookId;
    private String barcode;
    private CopyStatus status;
    private Long reservedForUserId;
    private LocalDateTime reservedUntil;
    private String conditionNote;
    private LocalDateTime createdAt;

    private String bookTitle;
    private String reservedForUserName;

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

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public CopyStatus getStatus() {
        return status;
    }

    public void setStatus(CopyStatus status) {
        this.status = status;
    }

    public Long getReservedForUserId() {
        return reservedForUserId;
    }

    public void setReservedForUserId(Long reservedForUserId) {
        this.reservedForUserId = reservedForUserId;
    }

    public LocalDateTime getReservedUntil() {
        return reservedUntil;
    }

    public void setReservedUntil(LocalDateTime reservedUntil) {
        this.reservedUntil = reservedUntil;
    }

    public String getConditionNote() {
        return conditionNote;
    }

    public void setConditionNote(String conditionNote) {
        this.conditionNote = conditionNote;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public String getReservedForUserName() {
        return reservedForUserName;
    }

    public void setReservedForUserName(String reservedForUserName) {
        this.reservedForUserName = reservedForUserName;
    }
}
