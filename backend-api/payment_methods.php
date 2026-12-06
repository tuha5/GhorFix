<?php
require __DIR__ . '/config.php';
require __DIR__ . '/payment_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$amount = max(0, (int)($in['amount'] ?? 0));
$reward = reward_offer($pdo, $userId, $amount);   // what this user would earn on this order

$methods = [];
foreach ($pdo->query('SELECT code, title, note, manual, enabled FROM payment_methods ORDER BY sort_order, code') as $m) {
    $methods[] = [
        'code'    => $m['code'],
        'title'   => $m['title'],
        'note'    => $m['note'],
        'enabled' => (bool)$m['enabled'],
        'manual'  => (bool)$m['manual'],
        'reward'  => $m['manual'] ? $reward : 0,   // only pay-now methods earn the reward
    ];
}

respond(['ok' => true, 'methods' => $methods]);