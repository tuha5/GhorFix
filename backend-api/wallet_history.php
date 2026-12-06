<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$b = $pdo->prepare('SELECT COALESCE(SUM(amount), 0) FROM wallet_transactions WHERE user_id = ?');
$b->execute([$userId]);

$st = $pdo->prepare('SELECT * FROM wallet_transactions WHERE user_id = ? ORDER BY id DESC LIMIT 100');
$st->execute([$userId]);

$items = [];
foreach ($st->fetchAll() as $r) {
    $items[] = [
        'id'     => (int)$r['id'],
        'amount' => (int)$r['amount'],            // positive = credit, negative = spent
        'type'   => $r['type'],
        'note'   => $r['note'] ?? '',
        'date'   => isset($r['created_at']) ? substr((string)$r['created_at'], 0, 16) : '',
    ];
}

respond(['ok' => true, 'balance' => (int)$b->fetchColumn(), 'items' => $items]);
