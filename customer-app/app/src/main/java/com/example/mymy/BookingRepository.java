package com.example.mymy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Holds the bookings last loaded from the server */
public class BookingRepository {

    private static final BookingRepository INSTANCE = new BookingRepository();

    public static BookingRepository get() {
        return INSTANCE;
    }

    private final List<Booking> bookings = new ArrayList<>();

    private BookingRepository() { }

    public void setAll(List<Booking> list) {
        bookings.clear();
        bookings.addAll(list);
    }

    public void add(Booking booking) {
        bookings.add(booking);
    }

    /** Upcoming = soonest first, the others = newest first */
    public List<Booking> getByStatus(Booking.Status status) {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookings) {
            if (b.status == status) result.add(b);
        }
        if (status == Booking.Status.UPCOMING) {
            Collections.sort(result, (a, b) -> Long.compare(a.timeMillis, b.timeMillis));
        } else {
            Collections.sort(result, (a, b) -> Long.compare(b.timeMillis, a.timeMillis));
        }
        return result;
    }

    public int count(Booking.Status status) {
        int n = 0;
        for (Booking b : bookings) {
            if (b.status == status) n++;
        }
        return n;
    }
}