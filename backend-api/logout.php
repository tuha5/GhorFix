<?php
require __DIR__ . '/config.php';
$in = input();

$token = $in['token'] ?? '';
if (is_string($token) && strlen($token) === 64) {
    if (!empty($in['all_devices'])) {
        // Log out everywhere: needs a valid token to know whose sessions to remove
        $uid = auth_user($in);
        db()->prepare('DELETE FROM auth_tokens WHERE user_id = ?')->execute([$uid]);
    } else {
        db()->prepare('DELETE FROM auth_tokens WHERE token_hash = ?')
            ->execute([hash('sha256', $token)]);
    }
}
respond(['ok' => true]);