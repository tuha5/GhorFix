package com.example.mymy;

public class PestService {
    public final String title;
    public final String description;
    public final String price;
    public final int options;

    public PestService(String title, String description, String price, int options) {
        this.title = title;
        this.description = description;
        this.price = price;
        this.options = options;
    }
}