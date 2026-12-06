<?php
require __DIR__ . '/config.php';
$in = input();
$pdo = db();

$phone = normalize_phone((string)($in['phone'] ?? ''));
if ($phone === null) fail('Enter a valid mobile number');

// Same answer whether or not the account exists, so nobody can test which numbers are registered
$generic = ['ok' => true, 'message' => 'Request received. Our team will contact you on this number with a reset code.'];

$u = $pdo->prepare('SELECT id FROM users WHERE phone = ? AND deleted_at IS NULL');
$u->execute([$phone]);
$userId = $u->fetchColumn();
if (!$userId) respond($generic);

// At most 3 requests per hour per number
$rate = $pdo->prepare('SELECT COUNT(*) FROM password_resets WHERE phone = ? AND created_at > DATE_SUB(NOW(), INTERVAL 1 HOUR)');
$rate->execute([$phone]);
if ((int)$rate->fetchColumn() >= 3) respond($generic);

// Old open requests are replaced by this one
$pdo->prepare("UPDATE password_resets SET status = 'expired' WHERE phone = ? AND status IN ('requested','code_issued')")
    ->execute([$phone]);
$pdo->prepare('INSERT INTO password_resets (user_id, phone) VALUES (?, ?)')->execute([(int)$userId, $phone]);

respond($generic);