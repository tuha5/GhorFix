<?php
require __DIR__ . '/config.php';
require __DIR__ . '/payment_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$bookingId = (int)($in['booking_id'] ?? 0);
$txn = strtoupper(trim((string)($in['txn_id'] ?? '')));
$sender = normalize_phone((string)($in['sender_phone'] ?? ''));

if (!preg_match('/^[A-Z0-9]{8,12}$/', $txn)) fail('Enter the transaction ID exactly as shown in your payment message');
if ($sender === null) fail('Enter the phone number you paid from');

// At most 5 attempts per hour per user, so nobody can guess transaction IDs
$rate = $pdo->prepare('SELECT COUNT(*) FROM payments WHERE user_id = ? AND created_at > DATE_SUB(NOW(), INTERVAL 1 HOUR)');
$rate->execute([$userId]);
if ((int)$rate->fetchColumn() >= 5) fail('Too many attempts. Please try again later.', 429);

$b = $pdo->prepare('SELECT id, price, payment_method, payment_status, status FROM bookings WHERE id = ? AND user_id = ?');
$b->execute([$bookingId, $userId]);
$booking = $b->fetch();
if (!$booking) fail('Booking not found', 404);
if ($booking['status'] === 'cancelled') fail('This booking was cancelled');
if ($booking['payment_status'] !== 'due') fail('This booking is already paid');

$method = strtolower($booking['payment_method']);
if (!in_array($method, ['bkash', 'nagad'], true)) fail('This booking does not use bKash or Nagad');

// One open payment at a time: wait for verification before sending another
$open = $pdo->prepare("SELECT 1 FROM payments WHERE booking_id = ? AND status = 'pending' LIMIT 1");
$open->execute([$bookingId]);
if ($open->fetchColumn()) fail('Your payment is already being verified');

try {
    $pdo->prepare(
        'INSERT INTO payments (booking_id, user_id, method, amount, txn_id, sender_phone)
         VALUES (?, ?, ?, ?, ?, ?)')
        ->execute([$bookingId, $userId, $method, (int)$booking['price'], $txn, $sender]);
} catch (PDOException $e) {
    // The same transaction ID can never be used twice (even on a rejected payment)
    if ($e->getCode() === '23000') fail('This transaction ID has already been used', 409);
    throw $e;
}

respond(['ok' => true, 'message' => 'Payment submitted. We will verify it shortly.']);