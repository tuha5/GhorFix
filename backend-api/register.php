<?php
require __DIR__ . '/config.php';
require __DIR__ . '/rate_limit.php';
$in = input();

$first = trim((string)($in['first_name'] ?? ''));
$last = trim((string)($in['last_name'] ?? ''));
$phone = normalize_phone((string)($in['phone'] ?? ''));
$email = trim((string)($in['email'] ?? ''));
$password = (string)($in['password'] ?? '');

if ($first === '' || mb_strlen($first) > 60) fail('Enter your first name');
if (mb_strlen($last) > 60) fail('Last name is too long');
if ($phone === null) fail('Enter a valid mobile number');
if ($email !== '' && !filter_var($email, FILTER_VALIDATE_EMAIL)) fail('Enter a valid email address');
if (strlen($password) < 6 || strlen($password) > 100) fail('Password must be 6 to 100 characters');

$pdo = db();

// At most 5 sign-up attempts per hour from one device address
$ip = client_ip();
rate_guard($pdo, 'register_ip', $ip, 5, 3600);
rate_hit($pdo, 'register_ip', $ip);

$check = $pdo->prepare('SELECT id FROM users WHERE phone = ?');
$check->execute([$phone]);
if ($check->fetch()) fail('This number is already registered. Please log in.', 409);

$ins = $pdo->prepare(
    'INSERT INTO users (first_name, last_name, phone, email, password_hash) VALUES (?, ?, ?, ?, ?)');
$ins->execute([$first, $last, $phone, $email === '' ? null : $email,
    password_hash($password, PASSWORD_DEFAULT)]);
$userId = (int)$pdo->lastInsertId();

$user = $pdo->prepare('SELECT * FROM users WHERE id = ?');
$user->execute([$userId]);

respond(['ok' => true, 'token' => new_token($userId), 'user' => user_json($user->fetch())]);