<?php
require __DIR__ . '/config.php';
require __DIR__ . '/referral_lib.php';
require __DIR__ . '/payment_lib.php';          // also loads notify_lib.php
$in = input();

if (!hash_equals(ADMIN_KEY, (string)($in['admin_key'] ?? ''))) fail('Forbidden', 403);

$id = (int)($in['booking_id'] ?? 0);
$pdo = db();

$get = $pdo->prepare("SELECT user_id, service FROM bookings WHERE id = ? AND status = 'upcoming'");
$get->execute([$id]);
$booking = $get->fetch();
if (!$booking) fail('Booking not found or not upcoming');
$userId = (int)$booking['user_id'];

// Cash jobs are marked paid when completed. bKash/Nagad become paid only when you verify the payment.
$pdo->prepare(
    "UPDATE bookings SET status = 'completed',
       payment_status = IF(payment_method = 'Cash', 'paid', payment_status)
     WHERE id = ?")->execute([$id]);

notify($pdo, $userId, 'booking', 'Service completed',
       $booking['service'] . ' (' . booking_code($id) . ') is completed. Tell us how it went: open Bookings and rate it.',
       'done:' . $id);

referral_reward_for_user($pdo, $userId);       // referral bonus after a first completed job
reward_online_payment($pdo, $id);              // pay-now reward, only if the payment was verified
respond(['ok' => true]);
