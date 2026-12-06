<?php
// Owner-only: the full editable list, including inactive rows.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$rows = $pdo->query('SELECT name, base, sections, active FROM service_pricing ORDER BY sort_order, id')->fetchAll();
foreach ($rows as &$r) {
    $r['base'] = (int)$r['base'];
    $r['active'] = (int)$r['active'];
    $decoded = json_decode($r['sections'], true);
    $r['sections'] = is_array($decoded) ? $decoded : [];
}
unset($r);

respond(['ok' => true, 'items' => $rows]);
