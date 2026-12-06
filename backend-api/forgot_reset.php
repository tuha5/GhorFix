<?php
require __DIR__ . '/config.php';
$in = input();
$pdo = db();

$phone = normalize_phone((string)($in['phone'] ?? ''));
$code = trim((string)($in['code'] ?? ''));
$new = (string)($in['new_password'] ?? '');

if ($phone === null || !preg_match('/^\d{6}$/', $code)) fail('Invalid or expired code');
if (strlen($new) < 6) fail('Password must be at least 6 characters');

$st = $pdo->prepare(
    "SELECT id, user_id, code_hash, attempts FROM password_resets
     WHERE phone = ? AND status = 'code_issued' AND expires_at > NOW()
     ORDER BY id DESC LIMIT 1");
$st->execute([$phone]);
$r = $st->fetch();
if (!$r) fail('Invalid or expired code');

if ((int)$r['attempts'] >= 5) {
    $pdo->prepare("UPDATE password_resets SET status = 'expired' WHERE id = ?")->execute([(int)$r['id']]);
    fail('Too many wrong attempts. Please request a new code.');
}

if (!password_verify($code, $r['code_hash'])) {
    $pdo->prepare('UPDATE password_resets SET attempts = attempts + 1 WHERE id = ?')->execute([(int)$r['id']]);
    fail('Invalid or expired code');
}

$pdo->beginTransaction();
$pdo->prepare('UPDATE users SET password_hash = ? WHERE id = ?')
    ->execute([password_hash($new, PASSWORD_DEFAULT), (int)$r['user_id']]);
$pdo->prepare('DELETE FROM auth_tokens WHERE user_id = ?')->execute([(int)$r['user_id']]);   // log out every device
$pdo->prepare("UPDATE password_resets SET status = 'used' WHERE id = ?")->execute([(int)$r['id']]);
$pdo->commit();

respond(['ok' => true]);