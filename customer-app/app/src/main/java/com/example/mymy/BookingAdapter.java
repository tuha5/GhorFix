package com.example.mymy;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.VH> {

    public interface Listener {
        void onCancel(Booking booking);
        void onReschedule(Booking booking);
        void onRate(Booking booking);
        void onRebook(Booking booking);
    }

    private final List<Booking> items = new ArrayList<>();
    private final Listener listener;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("EEE, d MMM yyyy  •  h:mm a", Locale.ENGLISH);
    private final NumberFormat priceFormat = NumberFormat.getInstance(Locale.US);

    public BookingAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Booking> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_booking, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Booking b = items.get(position);

        h.service.setText(b.service);
        h.bookingId.setText("Booking " + b.id);
        h.date.setText(dateFormat.format(new Date(b.timeMillis)));
        h.address.setText(b.address);
        h.worker.setText(b.worker != null ? b.worker : "Worker will be assigned soon");
        h.price.setText("৳" + priceFormat.format(b.price));

        if (b.paid) {
            h.payment.setText("Paid  •  " + b.paymentMethod);
            h.payment.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            h.payment.setText("Due  •  " + b.paymentMethod);
            h.payment.setTextColor(Color.parseColor("#4F46E5"));
        }

        styleStatus(h.status, b.status);
        bindActions(h, b);
    }

    private void styleStatus(TextView chip, Booking.Status status) {
        String label;
        String fg;
        String bg;
        switch (status) {
            case UPCOMING:
                label = "Upcoming"; fg = "#312E81"; bg = "#EEF2FF"; break;
            case COMPLETED:
                label = "Completed"; fg = "#2E7D32"; bg = "#E5F4E6"; break;
            default:
                label = "Cancelled"; fg = "#D32F2F"; bg = "#FCE8E6"; break;
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(chip.getResources().getDisplayMetrics().density * 10);
        shape.setColor(Color.parseColor(bg));
        chip.setBackground(shape);
        chip.setTextColor(Color.parseColor(fg));
        chip.setText(label);
    }

    private void bindActions(VH h, Booking b) {
        h.btnSecondary.setVisibility(View.VISIBLE);
        h.btnSecondary.setEnabled(true);
        h.btnSecondary.setAlpha(1f);

        switch (b.status) {
            case UPCOMING:
                h.btnSecondary.setText("Cancel");
                h.btnSecondary.setOnClickListener(v -> listener.onCancel(b));
                h.btnPrimary.setText("Reschedule");
                h.btnPrimary.setOnClickListener(v -> listener.onReschedule(b));
                break;

            case COMPLETED:
                if (b.rating > 0) {
                    h.btnSecondary.setText("Rated ★ " + b.rating);
                    h.btnSecondary.setEnabled(false);
                    h.btnSecondary.setAlpha(0.6f);
                } else {
                    h.btnSecondary.setText("Rate");
                    h.btnSecondary.setOnClickListener(v -> listener.onRate(b));
                }
                h.btnPrimary.setText("Book again");
                h.btnPrimary.setOnClickListener(v -> listener.onRebook(b));
                break;

            default: // CANCELLED
                h.btnSecondary.setVisibility(View.GONE);
                h.btnPrimary.setText("Book again");
                h.btnPrimary.setOnClickListener(v -> listener.onRebook(b));
                break;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView service, bookingId, status, date, address, worker, price, payment;
        final TextView btnSecondary, btnPrimary;

        VH(@NonNull View v) {
            super(v);
            service = v.findViewById(R.id.tvService);
            bookingId = v.findViewById(R.id.tvBookingId);
            status = v.findViewById(R.id.tvStatus);
            date = v.findViewById(R.id.tvDate);
            address = v.findViewById(R.id.tvAddress);
            worker = v.findViewById(R.id.tvWorker);
            price = v.findViewById(R.id.tvPrice);
            payment = v.findViewById(R.id.tvPayment);
            btnSecondary = v.findViewById(R.id.btnSecondary);
            btnPrimary = v.findViewById(R.id.btnPrimary);
        }
    }
}