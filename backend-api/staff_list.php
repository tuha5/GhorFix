<?php
// Owner: every manager and worker. Manager: only the workers of their own field.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
$me = staff_auth($in, ['owner', 'manager']);

$cols = 'id, name, phone, role, category, approval, active, UNIX_TIMESTAMP(created_at) AS ts';
if ($me['role'] === 'owner') {
    $st = db()->prepare("SELECT $cols FROM staff WHERE role <> 'owner'
                         ORDER BY (approval = 'pending') DESC, role, name");
    $st->execute();
} else {
    $st = db()->prepare("SELECT $cols FROM staff WHERE role = 'worker' AND category = ?
                         ORDER BY (approval = 'pending') DESC, name");
    $st->execute([(string)$me['category']]);
}

$items = array_map(function ($r) {
    return [
        'id'       => (int)$r['id'],
        'name'     => $r['name'],
        'phone'    => $r['phone'],
        'role'     => $r['role'],
        'category' => $r['category'] ?? '',
        'approval' => $r['approval'],
        'active'   => (int)$r['active'] === 1,
        'ts'       => (int)$r['ts'],
    ];
}, $st->fetchAll());

respond(['ok' => true, 'items' => $items]);
