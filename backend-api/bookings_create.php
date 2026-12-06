<?php
require __DIR__ . '/config.php';
require_once __DIR__ . '/notify_lib.php';
require_once __DIR__ . '/service_catalog.php';
$in = input();
$userId = auth_user($in);

$service = trim((string)($in['service'] ?? ''));
$details = trim((string)($in['details'] ?? ''));
$address = trim((string)($in['address'] ?? ''));
$note = trim((string)($in['note'] ?? ''));
$method = (string)($in['payment_method'] ?? 'Cash');
$ts = (int)($in['scheduled_ts'] ?? 0);
$base = (int)($in['base'] ?? 0);
$selectedRaw = $in['selected'] ?? [];

if ($service === '' || mb_strlen($service) > 120) fail('Invalid service');
if (mb_strlen($details) > 500) fail('Details are too long');
if (mb_strlen($address) < 5 || mb_strlen($address) > 255) fail('Enter your full address');
if (mb_strlen($note) > 255) fail('Note is too long');
if (!in_array($method, ['Cash', 'bKash', 'Nagad', 'Card'], true)) fail('Invalid payment method');
if ($ts < time() + 1800) fail('Please choose a time at least 30 minutes from now');
if (!is_array($selectedRaw)) fail('Invalid selection');

$selected = [];
foreach ($selectedRaw as $v) {
    if (!is_numeric($v)) fail('Invalid selection');
    $selected[] = (int)$v;
}

$pdo = db();

// The price is never taken from the app. The app only tells us which service and which options
// the customer picked; this recomputes the total itself, the same way the app's own screen does.
$config = sc_build($pdo, $service, $base);
if ($config === null) fail('This service is not available right now. Please try again later.');

$price = sc_total($config, $selected);
if ($price === null) fail('Invalid selection');

$ins = $pdo->prepare(
    'INSERT INTO bookings (user_id, service, details, address, note, price, payment_method, scheduled_ts)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
$ins->execute([$userId, $service, $details, $address, $note, $price, $method, $ts]);

$newId = (int)$pdo->lastInsertId();
$get = $pdo->prepare('SELECT * FROM bookings WHERE id = ?');
$get->execute([$newId]);

notify($pdo, $userId, 'booking', 'Booking placed',
       $service . ' is booked. We will assign a worker soon.', 'bk:' . $newId);

respond(['ok' => true, 'booking' => booking_json($get->fetch())]);
