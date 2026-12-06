package com.example.mymy;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BookingsFragment extends Fragment implements BookingAdapter.Listener {

    private final BookingRepository repo = BookingRepository.get();
    private final NotificationStore notifications = NotificationStore.get();
    private Booking.Status current = Booking.Status.UPCOMING;
    private BookingAdapter adapter;
    private RecyclerView rv;
    private View emptyState;
    private TextView tabUpcoming, tabCompleted, tabCancelled;
    private TextView tvEmptyTitle, tvEmptyMessage, tvBadge;

    public BookingsFragment() {
        super(R.layout.fragment_bookings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rv = view.findViewById(R.id.rvBookings);
        emptyState = view.findViewById(R.id.emptyState);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        tvBadge = view.findViewById(R.id.tvBadge);
        tabUpcoming = view.findViewById(R.id.tabUpcoming);
        tabCompleted = view.findViewById(R.id.tabCompleted);
        tabCancelled = view.findViewById(R.id.tabCancelled);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(this);
        rv.setAdapter(adapter);

        tabUpcoming.setOnClickListener(v -> selectTab(Booking.Status.UPCOMING));
        tabCompleted.setOnClickListener(v -> selectTab(Booking.Status.COMPLETED));
        tabCancelled.setOnClickListener(v -> selectTab(Booking.Status.CANCELLED));

        view.findViewById(R.id.btnBell).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
        updateBadge();                                            // cached count, shown instantly
        loadFromServer();
        notifications.refresh(requireContext(), this::updateBadge); // then the real one
    }

    private void loadFromServer() {
        ApiClient.post(requireContext(), "bookings_list.php", ApiClient.body(),
                new ApiClient.Callback() {
                    @Override
                    public void onSuccess(org.json.JSONObject response) {
                        if (!isAdded()) return;
                        List<Booking> list = new java.util.ArrayList<>();
                        org.json.JSONArray arr = response.optJSONArray("bookings");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                org.json.JSONObject o = arr.optJSONObject(i);
                                if (o != null) list.add(Booking.fromJson(o));
                            }
                        }
                        BookingRepository.get().setAll(list);
                        refresh();
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ------------------------------------------------------------ UI refresh

    private void selectTab(Booking.Status status) {
        current = status;
        refresh();
    }

    private void refresh() {
        List<Booking> list = repo.getByStatus(current);
        adapter.setItems(list);

        boolean empty = list.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);

        switch (current) {
            case UPCOMING:
                tvEmptyTitle.setText("No upcoming bookings");
                tvEmptyMessage.setText("Book a service from Home and it will show up here.");
                break;
            case COMPLETED:
                tvEmptyTitle.setText("No completed bookings yet");
                tvEmptyMessage.setText("Finished services will appear here.");
                break;
            default:
                tvEmptyTitle.setText("No cancelled bookings");
                tvEmptyMessage.setText("Cancelled services will appear here.");
                break;
        }

        tabUpcoming.setText("Upcoming (" + repo.count(Booking.Status.UPCOMING) + ")");
        tabCompleted.setText("Completed (" + repo.count(Booking.Status.COMPLETED) + ")");
        tabCancelled.setText("Cancelled (" + repo.count(Booking.Status.CANCELLED) + ")");
        styleTab(tabUpcoming, current == Booking.Status.UPCOMING);
        styleTab(tabCompleted, current == Booking.Status.COMPLETED);
        styleTab(tabCancelled, current == Booking.Status.CANCELLED);
    }

    private void styleTab(TextView tab, boolean selected) {
        tab.setBackgroundResource(selected ? R.drawable.bg_tab_selected : 0);
        tab.setTextColor(Color.parseColor(selected ? "#FFFFFF" : "#334155"));
    }

    private void updateBadge() {
        int unread = notifications.unreadCount();
        tvBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
        tvBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
    }

    // ------------------------------------------------------------ actions

    @Override
    public void onCancel(Booking booking) {
        final String[] reasons = {
                "Change of plans",
                "Booked by mistake",
                "Found a better price",
                "Need a different time",
                "Other"
        };
        final int[] selected = {0};

        new AlertDialog.Builder(requireContext())
                .setTitle("Cancel this booking?")
                .setSingleChoiceItems(reasons, 0, (d, which) -> selected[0] = which)
                .setPositiveButton("Cancel booking", (d, w) -> {
                    final String reason = reasons[selected[0]];
                    ApiClient.post(requireContext(), "bookings_cancel.php",
                            ApiClient.body("booking_id", booking.dbId, "reason", reason),
                            new ApiClient.Callback() {
                                @Override
                                public void onSuccess(org.json.JSONObject response) {
                                    if (!isAdded()) return;
                                    booking.status = Booking.Status.CANCELLED;
                                    booking.cancelReason = reason;
                                    notifications.add(AppNotification.Type.BOOKING, "Booking cancelled",
                                            booking.service + " (" + booking.id + ") has been cancelled.");
                                    Toast.makeText(requireContext(), "Booking cancelled", Toast.LENGTH_SHORT).show();
                                    refresh();
                                    updateBadge();
                                }

                                @Override
                                public void onError(String message, int statusCode) {
                                    if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                                }
                            });
                })
                .setNegativeButton("Keep booking", null)
                .show();
    }

    @Override
    public void onReschedule(Booking booking) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(booking.timeMillis);

        DatePickerDialog datePicker = new DatePickerDialog(requireContext(),
                (view, year, month, day) -> {
                    new TimePickerDialog(requireContext(), (tp, hour, minute) -> {
                        Calendar picked = Calendar.getInstance();
                        picked.set(year, month, day, hour, minute, 0);

                        if (picked.getTimeInMillis() <= System.currentTimeMillis()) {
                            Toast.makeText(requireContext(),
                                    "Please choose a future time", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        final long newTime = picked.getTimeInMillis();
                        ApiClient.post(requireContext(), "bookings_reschedule.php",
                                ApiClient.body("booking_id", booking.dbId, "scheduled_ts", newTime / 1000L),
                                new ApiClient.Callback() {
                                    @Override
                                    public void onSuccess(org.json.JSONObject response) {
                                        if (!isAdded()) return;
                                        booking.timeMillis = newTime;
                                        String when = new SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH)
                                                .format(new Date(newTime));
                                        notifications.add(AppNotification.Type.BOOKING, "Booking rescheduled",
                                                booking.service + " is now set for " + when + ".");
                                        Toast.makeText(requireContext(), "Booking rescheduled",
                                                Toast.LENGTH_SHORT).show();
                                        refresh();
                                        updateBadge();
                                    }

                                    @Override
                                    public void onError(String message, int statusCode) {
                                        if (isAdded()) Toast.makeText(requireContext(), message,
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                    }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show();
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));

        datePicker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePicker.show();
    }

    @Override
    public void onRate(Booking booking) {
        RatingBar ratingBar = new RatingBar(requireContext());
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(1f);
        ratingBar.setRating(5f);

        LinearLayout wrap = new LinearLayout(requireContext());
        wrap.setGravity(Gravity.CENTER);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        wrap.setPadding(pad, pad, pad, 0);
        wrap.addView(ratingBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(requireContext())
                .setTitle("Rate " + booking.service)
                .setView(wrap)
                .setPositiveButton("Submit", (d, w) -> {
                    final int stars = Math.max(1, (int) ratingBar.getRating());
                    ApiClient.post(requireContext(), "bookings_rate.php",
                            ApiClient.body("booking_id", booking.dbId, "rating", stars),
                            new ApiClient.Callback() {
                                @Override
                                public void onSuccess(org.json.JSONObject response) {
                                    if (!isAdded()) return;
                                    booking.rating = stars;
                                    Toast.makeText(requireContext(), "Thanks for your feedback",
                                            Toast.LENGTH_SHORT).show();
                                    refresh();
                                }

                                @Override
                                public void onError(String message, int statusCode) {
                                    if (isAdded()) Toast.makeText(requireContext(), message,
                                            Toast.LENGTH_LONG).show();
                                }
                            });
                })
                .setNegativeButton("Not now", null)
                .show();
    }

    @Override
    public void onRebook(Booking booking) {
        // TODO: open the booking flow for booking.service
        ServiceBookingActivity.open(requireContext(), booking.service);
    }
}