<?php
// A worker's own jobs. tab = active (upcoming) | done
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
$me = staff_auth($in, ['worker']);

$tab = (string)($in['tab'] ?? 'active');
$where = $tab === 'done' ? "b.status IN ('completed','cancelled')" : "b.status = 'upcoming'";
$order = $tab === 'done' ? 'b.scheduled_ts DESC' : 'b.scheduled_ts ASC';

$st = db()->prepare(
    "SELECT b.*, u.first_name, u.last_name, u.phone AS cphone,
            UNIX_TIMESTAMP(b.started_at) AS st_ts, UNIX_TIMESTAMP(b.finished_at) AS fin_ts
     FROM bookings b LEFT JOIN users u ON u.id = b.user_id
     WHERE b.worker_id = ? AND $where ORDER BY $order LIMIT 60");
$st->execute([(int)$me['id']]);

$items = array_map(function ($b) {
    return [
        'id'             => (int)$b['id'],
        'code'           => '#BK' . (1000 + (int)$b['id']),
        'service'        => $b['service'],
        'details'        => (string)$b['details'],
        'address'        => $b['address'],
        'note'           => (string)$b['note'],
        'price'          => (int)$b['price'],
        'payment_method' => $b['payment_method'],
        'payment_status' => $b['payment_status'],
        'status'         => $b['status'],
        'scheduled_ts'   => (int)$b['scheduled_ts'],
        'started_ts'     => $b['st_ts'] === null ? 0 : (int)$b['st_ts'],
        'finished_ts'    => $b['fin_ts'] === null ? 0 : (int)$b['fin_ts'],
        'customer_name'  => trim($b['first_name'] . ' ' . $b['last_name']),
        'customer_phone' => (string)$b['cphone'],
    ];
}, $st->fetchAll());

respond(['ok' => true, 'items' => $items]);
