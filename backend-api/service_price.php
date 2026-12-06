<?php
// Quote endpoint: returns what a booking would cost for the given selections, using the exact
// same pricing engine bookings_create.php uses. Lets the checkout screen show the real total
// before the customer confirms, without duplicating any pricing logic.
require __DIR__ . '/config.php';
require __DIR__ . '/service_catalog.php';
$in = input();
auth_user($in);

$service = trim((string)($in['service'] ?? ''));
$base = (int)($in['base'] ?? 0);
$selectedRaw = $in['selected'] ?? [];
if (!is_array($selectedRaw)) fail('Invalid selection');

$selected = [];
foreach ($selectedRaw as $v) {
    if (!is_numeric($v)) fail('Invalid selection');
    $selected[] = (int)$v;
}

$pdo = db();
$config = sc_build($pdo, $service, $base);
if ($config === null) fail('This service is not available right now', 404);

$price = sc_total($config, $selected);
if ($price === null) fail('Invalid selection');

respond(['ok' => true, 'service' => $service, 'price' => $price]);
