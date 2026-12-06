<?php
// Customer app: fetches one service's live pricing config (base + sections) so the booking
// screen can render its options from the database instead of hardcoded values.
require __DIR__ . '/config.php';
$in = input();
auth_user($in);
$pdo = db();

$name = trim((string)($in['service'] ?? ''));
$s = $pdo->prepare('SELECT base, sections FROM service_pricing WHERE name = ? AND active = 1');
$s->execute([$name]);
$row = $s->fetch();
if (!$row) fail('This service is not available right now', 404);

$sections = json_decode($row['sections'], true);
respond(['ok' => true, 'base' => (int)$row['base'], 'sections' => is_array($sections) ? $sections : []]);
