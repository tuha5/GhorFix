<?php
require __DIR__ . '/config.php';
$in = input();
$token = $in['token'] ?? '';
if (is_string($token) && strlen($token) === 64) {
    $hash = hash('sha256', $token);
    $pdo = db();
    $pdo->prepare('DELETE FROM staff_devices WHERE token_hash = ?')->execute([$hash]);   // no more pushes to this phone
    $pdo->prepare('DELETE FROM staff_tokens WHERE token_hash = ?')->execute([$hash]);
}
respond(['ok' => true]);
