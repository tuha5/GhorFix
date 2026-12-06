<?php
// The notification list. Send {"mark_read": true} to mark everything read after loading.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
$me = staff_auth($in);
$pdo = db();

$st = $pdo->prepare(
    'SELECT id, title, body, type, ref_id, is_read, UNIX_TIMESTAMP(created_at) AS ts
     FROM staff_notifications WHERE staff_id = ? ORDER BY id DESC LIMIT 50');
$st->execute([(int)$me['id']]);

$items = array_map(function ($r) {
    return [
        'id'     => (int)$r['id'],
        'title'  => $r['title'],
        'body'   => $r['body'],
        'type'   => $r['type'],
        'ref_id' => $r['ref_id'] === null ? 0 : (int)$r['ref_id'],
        'unread' => (int)$r['is_read'] === 0,
        'ts'     => (int)$r['ts'],
    ];
}, $st->fetchAll());

if (!empty($in['mark_read'])) {
    $pdo->prepare('UPDATE staff_notifications SET is_read = 1 WHERE staff_id = ? AND is_read = 0')
        ->execute([(int)$me['id']]);
}

respond(['ok' => true, 'items' => $items]);
