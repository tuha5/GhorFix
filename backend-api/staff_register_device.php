<?php
// The app sends its Firebase push token here after login.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
$me = staff_auth($in);

$fcm = (string)($in['fcm_token'] ?? '');
if ($fcm === '' || strlen($fcm) > 255 || !preg_match('/^[A-Za-z0-9:_\-\.]+$/', $fcm)) fail('Invalid device token');

db()->prepare(
    'INSERT INTO staff_devices (staff_id, token_hash, fcm_token) VALUES (?, ?, ?)
     ON DUPLICATE KEY UPDATE staff_id = VALUES(staff_id), token_hash = VALUES(token_hash)')
    ->execute([(int)$me['id'], hash('sha256', (string)$in['token']), $fcm]);

respond(['ok' => true]);
