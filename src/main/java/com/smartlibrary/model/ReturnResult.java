package com.smartlibrary.model;

import java.math.BigDecimal;

public class ReturnResult {
    private long loanId;
    private String copyBarcode;
    private String bookTitle;
    private boolean reservedForWaitlist;
    private String reservedUserName;
    private int overdueDays;
    private BigDecimal penaltyAmount = BigDecimal.ZERO;

    public long getLoanId() {
        return loanId;
    }

    public void setLoanId(long loanId) {
        this.loanId = loanId;
    }

    public String getCopyBarcode() {
        return copyBarcode;
    }

    public void setCopyBarcode(String copyBarcode) {
        this.copyBarcode = copyBarcode;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public boolean isReservedForWaitlist() {
        return reservedForWaitlist;
    }

    public void setReservedForWaitlist(boolean reservedForWaitlist) {
        this.reservedForWaitlist = reservedForWaitlist;
    }

    public String getReservedUserName() {
        return reservedUserName;
    }

    public void setReservedUserName(String reservedUserName) {
        this.reservedUserName = reservedUserName;
    }

    public int getOverdueDays() {
        return overdueDays;
    }

    public void setOverdueDays(int overdueDays) {
        this.overdueDays = overdueDays;
    }

    public BigDecimal getPenaltyAmount() {
        return penaltyAmount;
    }

    public void setPenaltyAmount(BigDecimal penaltyAmount) {
        this.penaltyAmount = penaltyAmount;
    }
}
