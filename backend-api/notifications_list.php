<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$st = $pdo->prepare(
    'SELECT id, type, title, body, is_read, UNIX_TIMESTAMP(created_at) AS ts
     FROM notifications WHERE user_id = ? ORDER BY id DESC LIMIT 50');
$st->execute([$userId]);

$items = [];
foreach ($st->fetchAll() as $r) {
    $items[] = [
        'id'    => (int)$r['id'],
        'type'  => $r['type'],
        'title' => $r['title'],
        'body'  => $r['body'],
        'read'  => (bool)$r['is_read'],
        'ts'    => (int)$r['ts'],            // unix seconds
    ];
}

$u = $pdo->prepare('SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0');
$u->execute([$userId]);

respond(['ok' => true, 'unread' => (int)$u->fetchColumn(), 'items' => $items]);
