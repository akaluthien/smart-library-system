package com.smartlibrary.model;

import com.smartlibrary.model.enums.WorkspaceType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class DashboardStats {
    private int activeWorkspaces;
    private int occupiedWorkspaces;
    private double occupancyRate;
    private int activeLoansCount;
    private int overdueLoansCount;
    private int totalBooksCount;
    private int totalCopiesCount;
    private int availableCopiesCount;
    private int unpaidPenaltyCount;
    private BigDecimal unpaidPenaltyTotal = BigDecimal.ZERO;
    private int activeWaitlistCount;
    private List<PopularBookStat> topBooks = new ArrayList<>();
    private Map<WorkspaceType, Integer> bookingsByType = new EnumMap<>(WorkspaceType.class);
    private List<Loan> overdueLoans = new ArrayList<>();

    public int getActiveWorkspaces() {
        return activeWorkspaces;
    }

    public void setActiveWorkspaces(int activeWorkspaces) {
        this.activeWorkspaces = activeWorkspaces;
    }

    public int getOccupiedWorkspaces() {
        return occupiedWorkspaces;
    }

    public void setOccupiedWorkspaces(int occupiedWorkspaces) {
        this.occupiedWorkspaces = occupiedWorkspaces;
    }

    public double getOccupancyRate() {
        return occupancyRate;
    }

    public void setOccupancyRate(double occupancyRate) {
        this.occupancyRate = occupancyRate;
    }

    public int getActiveLoansCount() {
        return activeLoansCount;
    }

    public void setActiveLoansCount(int activeLoansCount) {
        this.activeLoansCount = activeLoansCount;
    }

    public int getOverdueLoansCount() {
        return overdueLoansCount;
    }

    public void setOverdueLoansCount(int overdueLoansCount) {
        this.overdueLoansCount = overdueLoansCount;
    }

    public int getTotalBooksCount() {
        return totalBooksCount;
    }

    public void setTotalBooksCount(int totalBooksCount) {
        this.totalBooksCount = totalBooksCount;
    }

    public int getTotalCopiesCount() {
        return totalCopiesCount;
    }

    public void setTotalCopiesCount(int totalCopiesCount) {
        this.totalCopiesCount = totalCopiesCount;
    }

    public int getAvailableCopiesCount() {
        return availableCopiesCount;
    }

    public void setAvailableCopiesCount(int availableCopiesCount) {
        this.availableCopiesCount = availableCopiesCount;
    }

    public int getUnpaidPenaltyCount() {
        return unpaidPenaltyCount;
    }

    public void setUnpaidPenaltyCount(int unpaidPenaltyCount) {
        this.unpaidPenaltyCount = unpaidPenaltyCount;
    }

    public BigDecimal getUnpaidPenaltyTotal() {
        return unpaidPenaltyTotal;
    }

    public void setUnpaidPenaltyTotal(BigDecimal unpaidPenaltyTotal) {
        this.unpaidPenaltyTotal = unpaidPenaltyTotal;
    }

    public int getActiveWaitlistCount() {
        return activeWaitlistCount;
    }

    public void setActiveWaitlistCount(int activeWaitlistCount) {
        this.activeWaitlistCount = activeWaitlistCount;
    }

    public List<PopularBookStat> getTopBooks() {
        return topBooks;
    }

    public void setTopBooks(List<PopularBookStat> topBooks) {
        this.topBooks = topBooks;
    }

    public Map<WorkspaceType, Integer> getBookingsByType() {
        return bookingsByType;
    }

    public void setBookingsByType(Map<WorkspaceType, Integer> bookingsByType) {
        this.bookingsByType = bookingsByType;
    }

    public List<Loan> getOverdueLoans() {
        return overdueLoans;
    }

    public void setOverdueLoans(List<Loan> overdueLoans) {
        this.overdueLoans = overdueLoans;
    }
}
