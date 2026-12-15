package com.smartlibrary.model;

public class PopularBookStat {
    private final String title;
    private final String author;
    private final int loanCount;

    public PopularBookStat(String title, String author, int loanCount) {
        this.title = title;
        this.author = author;
        this.loanCount = loanCount;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getLoanCount() {
        return loanCount;
    }
}
