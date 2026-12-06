<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);

$id = (int)($in['booking_id'] ?? 0);
$ts = (int)($in['scheduled_ts'] ?? 0);
if ($ts < time() + 1800) fail('Please choose a time at least 30 minutes from now');

$stmt = db()->prepare(
    "UPDATE bookings SET scheduled_ts = ?
     WHERE id = ? AND user_id = ? AND status = 'upcoming'");
$stmt->execute([$ts, $id, $userId]);

if ($stmt->rowCount() === 0) fail('This booking can no longer be rescheduled');
respond(['ok' => true]);