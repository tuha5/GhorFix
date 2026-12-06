<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();

$phone    = normalize_phone((string)($in['phone'] ?? ''));
$password = (string)($in['password'] ?? '');
$role     = (string)($in['role'] ?? '');

if (!in_array($role, ['owner', 'manager', 'worker'], true)) fail('Choose how you want to log in');

// Same message for "no such number" and "wrong password" on purpose
$bad = 'Wrong mobile number or password';
if ($phone === null || $password === '') fail($bad);

$pdo = db();
$stmt = $pdo->prepare(
    'SELECT *, (locked_until IS NOT NULL AND locked_until > NOW()) AS is_locked FROM staff WHERE phone = ?');
$stmt->execute([$phone]);
$staff = $stmt->fetch();

if (!$staff) { usleep(600000); fail($bad); }
if ((int)$staff['is_locked'] === 1) fail('Too many wrong attempts. Try again in 15 minutes.', 429);

if (!password_verify($password, $staff['password_hash'])) {
    // 5 wrong passwords lock the account for 15 minutes
    $pdo->prepare(
        'UPDATE staff SET
           locked_until    = IF(failed_attempts + 1 >= 5, DATE_ADD(NOW(), INTERVAL 15 MINUTE), locked_until),
           failed_attempts = IF(failed_attempts + 1 >= 5, 0, failed_attempts + 1)
         WHERE id = ?')->execute([(int)$staff['id']]);
    fail($bad);
}

// Password is right from here on
// The owner is never subject to approval; everyone else must be approved and active
if ($staff['role'] !== 'owner') {
    if ($staff['approval'] === 'pending')  fail("Your registration is waiting for the owner's approval.", 403);
    if ($staff['approval'] === 'rejected') fail('Your registration was not approved. Contact the owner.', 403);
    if ((int)$staff['active'] !== 1)       fail('This account is switched off. Contact the owner.', 403);
}
if ($staff['role'] !== $role)          fail('This number is not registered as ' . ucfirst($role), 403);

$pdo->prepare('UPDATE staff SET failed_attempts = 0, locked_until = NULL WHERE id = ?')
    ->execute([(int)$staff['id']]);

respond(['ok' => true, 'token' => staff_new_token((int)$staff['id']), 'staff' => staff_json($staff)]);
