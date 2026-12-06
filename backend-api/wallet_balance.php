<?php
require __DIR__ . '/config.php';
require __DIR__ . '/referral_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$tx = $pdo->prepare(
    'SELECT amount, type, note, UNIX_TIMESTAMP(created_at) AS ts
     FROM wallet_transactions WHERE user_id = ? ORDER BY id DESC LIMIT 30');
$tx->execute([$userId]);

respond([
    'ok' => true,
    'balance' => wallet_balance($pdo, $userId),
    'transactions' => array_map(function ($t) {
        return ['amount' => (int)$t['amount'], 'type' => $t['type'],
                'note' => $t['note'], 'ts' => (int)$t['ts']];
    }, $tx->fetchAll()),
]);