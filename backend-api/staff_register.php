<?php
// A new manager or worker signs up. The account stays 'pending' until the owner approves it.
// The owner account can NOT be created here (only create_owner.php can, and only once).
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();

$name     = trim((string)($in['name'] ?? ''));
$phone    = normalize_phone((string)($in['phone'] ?? ''));
$password = (string)($in['password'] ?? '');
$role     = (string)($in['role'] ?? '');
$category = trim((string)($in['category'] ?? ''));

if (mb_strlen($name) < 2 || mb_strlen($name) > 80)        fail('Enter your full name');
if ($phone === null)                                       fail('Enter a valid mobile number');
if (!in_array($role, ['manager', 'worker'], true))         fail('Choose Manager or Worker');
if (!in_array($category, staff_categories(), true))        fail('Choose your field of work');
if (strlen($password) < 8 || strlen($password) > 100)      fail('Password must be 8 to 100 characters');

$pdo = db();
$ip = substr((string)($_SERVER['REMOTE_ADDR'] ?? ''), 0, 45);

// Stops someone filling the approval list with junk
$cnt = $pdo->prepare('SELECT COUNT(*) FROM staff WHERE reg_ip = ? AND created_at > DATE_SUB(NOW(), INTERVAL 1 HOUR)');
$cnt->execute([$ip]);
if ((int)$cnt->fetchColumn() >= 5) fail('Too many registrations from this connection. Try again later.', 429);

$check = $pdo->prepare('SELECT id FROM staff WHERE phone = ?');
$check->execute([$phone]);
if ($check->fetch()) fail('This number is already registered. Please log in.', 409);

try {
    $pdo->prepare(
        "INSERT INTO staff (name, phone, password_hash, role, category, approval, reg_ip)
         VALUES (?, ?, ?, ?, ?, 'pending', ?)")
        ->execute([$name, $phone, password_hash($password, PASSWORD_DEFAULT), $role, $category, $ip]);
} catch (PDOException $e) {
    if ($e->getCode() === '23000') fail('This number is already registered. Please log in.', 409);
    throw $e;
}

respond(['ok' => true, 'message' => 'Registration sent. You can log in after the owner approves you.']);
