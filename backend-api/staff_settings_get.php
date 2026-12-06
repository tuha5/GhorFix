<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$settings = [];
foreach ($pdo->query('SELECT k,v FROM app_settings') as $r) $settings[$r['k']] = $r['v'];
$methods = $pdo->query('SELECT code,title,note,manual,account_number,account_type,enabled FROM payment_methods ORDER BY sort_order,code')->fetchAll();

respond(['ok' => true, 'settings' => $settings, 'methods' => $methods]);