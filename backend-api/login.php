<?php
require __DIR__ . '/config.php';
require __DIR__ . '/rate_limit.php';
$in = input();

$phone = normalize_phone((string)($in['phone'] ?? ''));
$password = (string)($in['password'] ?? '');

// Same message for "no such number" and "wrong password" on purpose
$bad = 'Wrong mobile number or password';

$pdo = db();
$ip = client_ip();
rate_guard($pdo, 'login_ip', $ip, 30, 900);                 // 30 tries per device address per 15 min

if ($phone === null || $password === '') {
    rate_hit($pdo, 'login_ip', $ip);
    fail($bad);
}

rate_guard($pdo, 'login_phone', $phone, 8, 900);            // 8 wrong tries per number per 15 min

$stmt = $pdo->prepare('SELECT * FROM users WHERE phone = ?');
$stmt->execute([$phone]);
$user = $stmt->fetch();

if (!$user || !password_verify($password, $user['password_hash'])) {
    rate_hit($pdo, 'login_phone', $phone);
    rate_hit($pdo, 'login_ip', $ip);
    fail($bad);
}

rate_clear($pdo, 'login_phone', $phone);                    // a correct login resets the counter

respond(['ok' => true, 'token' => new_token((int)$user['id']), 'user' => user_json($user)]);