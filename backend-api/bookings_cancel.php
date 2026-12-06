<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);

$id = (int)($in['booking_id'] ?? 0);
$reason = mb_substr(trim((string)($in['reason'] ?? '')), 0, 120);

$stmt = db()->prepare(
    "UPDATE bookings SET status = 'cancelled', cancel_reason = ?
     WHERE id = ? AND user_id = ? AND status = 'upcoming'");
$stmt->execute([$reason, $id, $userId]);

if ($stmt->rowCount() === 0) fail('This booking can no longer be cancelled');
respond(['ok' => true]);