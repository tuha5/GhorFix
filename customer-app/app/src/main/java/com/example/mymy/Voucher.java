package com.example.mymy;

public class Voucher {
    public final String title;
    public final String expiry;
    public final boolean used;

    public Voucher(String title, String expiry, boolean used) {
        this.title = title;
        this.expiry = expiry;
        this.used = used;
    }
}