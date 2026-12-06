<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);

$id = (int)($in['booking_id'] ?? 0);
$rating = (int)($in['rating'] ?? 0);
if ($rating < 1 || $rating > 5) fail('Rating must be 1 to 5');

$stmt = db()->prepare(
    "UPDATE bookings SET rating = ?
     WHERE id = ? AND user_id = ? AND status = 'completed' AND rating = 0");
$stmt->execute([$rating, $id, $userId]);

if ($stmt->rowCount() === 0) fail('This booking cannot be rated');
respond(['ok' => true]);