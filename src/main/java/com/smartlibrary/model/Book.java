package com.smartlibrary.model;

import java.time.LocalDateTime;

public class Book {
    private long id;
    private String isbn;
    private String title;
    private String author;
    private String category;
    private String publisher;
    private Integer publishYear;
    private String shelfLocation;
    private String description;
    private LocalDateTime createdAt;

    private int totalCopies;
    private int availableCopies;
    private boolean reservedForCurrentUser;
    private Long currentUserWaitlistId;
    private boolean loanedByCurrentUser;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public Integer getPublishYear() {
        return publishYear;
    }

    public void setPublishYear(Integer publishYear) {
        this.publishYear = publishYear;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public void setShelfLocation(String shelfLocation) {
        this.shelfLocation = shelfLocation;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    public boolean isReservedForCurrentUser() {
        return reservedForCurrentUser;
    }

    public void setReservedForCurrentUser(boolean reservedForCurrentUser) {
        this.reservedForCurrentUser = reservedForCurrentUser;
    }

    public Long getCurrentUserWaitlistId() {
        return currentUserWaitlistId;
    }

    public void setCurrentUserWaitlistId(Long currentUserWaitlistId) {
        this.currentUserWaitlistId = currentUserWaitlistId;
    }

    public boolean isOnWaitlistForCurrentUser() {
        return currentUserWaitlistId != null;
    }

    public boolean isLoanedByCurrentUser() {
        return loanedByCurrentUser;
    }

    public void setLoanedByCurrentUser(boolean loanedByCurrentUser) {
        this.loanedByCurrentUser = loanedByCurrentUser;
    }
}
