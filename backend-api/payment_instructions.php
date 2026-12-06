<?php
require __DIR__ . '/config.php';
require __DIR__ . '/payment_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$bookingId = (int)($in['booking_id'] ?? 0);

$b = $pdo->prepare('SELECT id, price, payment_method, payment_status, status FROM bookings WHERE id = ? AND user_id = ?');
$b->execute([$bookingId, $userId]);
$booking = $b->fetch();
if (!$booking) fail('Booking not found', 404);
if ($booking['status'] === 'cancelled') fail('This booking was cancelled');
if ($booking['payment_status'] !== 'due') fail('This booking is already paid');

$code = strtolower($booking['payment_method']);          // bkash / nagad
$m = $pdo->prepare('SELECT title, account_number, account_type, enabled, manual FROM payment_methods WHERE code = ?');
$m->execute([$code]);
$method = $m->fetch();
if (!$method || !$method['manual']) fail('This payment method does not need a transfer');
if (!$method['enabled'] || !$method['account_number']) fail('This payment method is not available right now');

// Latest payment attempt for this booking, so the app can show "verifying" or "rejected"
$p = $pdo->prepare('SELECT status, reject_reason FROM payments WHERE booking_id = ? ORDER BY id DESC LIMIT 1');
$p->execute([$bookingId]);
$last = $p->fetch();

respond([
    'ok'            => true,
    'method'        => $code,
    'title'         => $method['title'],
    'account'       => $method['account_number'],
    'account_type'  => $method['account_type'] ?? '',
    'amount'        => (int)$booking['price'],
    'reference'     => booking_code((int)$booking['id']),
    'reward'        => reward_offer($pdo, $userId, (int)$booking['price']),
    'state'         => $last ? ($last['status'] === 'rejected' ? 'rejected' : 'pending') : 'none',
    'reject_reason' => $last['reject_reason'] ?? '',
]);