<?php
require __DIR__ . '/config.php';
require __DIR__ . '/referral_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$code = ensure_referral_code($pdo, $userId);

$stats = $pdo->prepare(
    "SELECT COUNT(*) AS invited, COALESCE(SUM(status = 'rewarded'), 0) AS rewarded
     FROM referrals WHERE referrer_id = ?");
$stats->execute([$userId]);
$s = $stats->fetch();

$used = $pdo->prepare('SELECT 1 FROM referrals WHERE referee_id = ?');
$used->execute([$userId]);

respond([
    'ok' => true,
    'code' => $code,
    'bonus' => REFERRAL_BONUS,
    'invited' => (int)$s['invited'],
    'rewarded' => (int)$s['rewarded'],
    'earned' => (int)$s['rewarded'] * REFERRAL_BONUS,
    'already_redeemed' => (bool)$used->fetchColumn(),
]);