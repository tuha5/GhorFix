<?php
require __DIR__ . '/config.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$u = $pdo->prepare('SELECT password_hash FROM users WHERE id = ? AND deleted_at IS NULL');
$u->execute([$userId]);
$hash = $u->fetchColumn();
if (!$hash) fail('Account not found', 404);

// 403, not 401: a wrong password must not log the user out in the app
if (!password_verify((string)($in['password'] ?? ''), $hash)) fail('Wrong password', 403);

$check = function (string $sql, string $message) use ($pdo, $userId) {
    $s = $pdo->prepare($sql);
    $s->execute([$userId]);
    if ((int)$s->fetchColumn() > 0) fail($message);
};
$check("SELECT COUNT(*) FROM bookings WHERE user_id = ? AND status = 'upcoming'",
       'You have upcoming bookings. Please cancel them first.');
$check("SELECT COUNT(*) FROM payments WHERE user_id = ? AND status = 'pending'",
       'A payment is being verified. Please try again after it is confirmed.');
$check("SELECT COUNT(*) FROM bookings WHERE user_id = ? AND status = 'completed' AND payment_status = 'due'",
       'You have an unpaid completed booking. Please pay it first.');

$pdo->beginTransaction();
$pdo->prepare(
    "UPDATE users SET first_name = 'Deleted', last_name = 'User', phone = ?, email = ?, address = '',
                      password_hash = ?, deleted_at = NOW()
     WHERE id = ?")
    ->execute(['del' . $userId, 'deleted' . $userId . '@deleted.invalid',
               password_hash(bin2hex(random_bytes(16)), PASSWORD_DEFAULT), $userId]);
$pdo->prepare('DELETE FROM auth_tokens WHERE user_id = ?')->execute([$userId]);
$pdo->commit();

respond(['ok' => true]);