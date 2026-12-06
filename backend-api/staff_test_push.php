<?php
// Sends a test notification to the person who is logged in, to check the Firebase setup.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/fcm_lib.php';
$in = input();
$me = staff_auth($in);
notify_staff(db(), (int)$me['id'], 'Test notification', 'Push notifications are working.', 'test');
respond(['ok' => true]);
