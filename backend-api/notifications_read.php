<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

if (!empty($in['all'])) {
    $pdo->prepare('UPDATE notifications SET is_read = 1 WHERE user_id = ?')->execute([$userId]);
} else {
    $pdo->prepare('UPDATE notifications SET is_read = 1 WHERE user_id = ? AND id = ?')
        ->execute([$userId, (int)($in['id'] ?? 0)]);
}
respond(['ok' => true]);
