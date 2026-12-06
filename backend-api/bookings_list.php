<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);

$stmt = db()->prepare('SELECT * FROM bookings WHERE user_id = ? ORDER BY scheduled_ts DESC LIMIT 200');
$stmt->execute([$userId]);

respond(['ok' => true, 'bookings' => array_map('booking_json', $stmt->fetchAll())]);