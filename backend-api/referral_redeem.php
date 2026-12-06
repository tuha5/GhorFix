<?php
require __DIR__ . '/config.php';
require __DIR__ . '/referral_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$code = strtoupper(trim((string)($in['code'] ?? '')));
if (!preg_match('/^[A-Z0-9]{8}$/', $code)) fail('Enter a valid 8-character code');

$find = $pdo->prepare('SELECT id FROM users WHERE referral_code = ?');
$find->execute([$code]);
$referrer = $find->fetchColumn();
if (!$referrer) fail('This code does not exist');
if ((int)$referrer === $userId) fail("You can't use your own code");

// Referral codes are for new customers: no earlier bookings
$has = $pdo->prepare('SELECT 1 FROM bookings WHERE user_id = ? LIMIT 1');
$has->execute([$userId]);
if ($has->fetchColumn()) fail('Referral codes can only be used before your first booking');

try {
    $pdo->prepare('INSERT INTO referrals (referrer_id, referee_id, code) VALUES (?, ?, ?)')
        ->execute([(int)$referrer, $userId, $code]);
} catch (PDOException $e) {
    if ($e->getCode() === '23000') fail('You have already used a referral code', 409);
    throw $e;
}

respond(['ok' => true, 'message' => 'Code applied! You will get ৳' . REFERRAL_BONUS
    . ' after your first completed booking.']);