<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$rows = $pdo->query('SELECT name,category,price,active FROM services ORDER BY sort_order,id')->fetchAll();
respond(['ok' => true, 'items' => $rows]);
