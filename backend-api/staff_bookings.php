<?php
// Booking list for the owner / managers. tab = need_worker | assigned | done
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/booking_lib.php';
$in = input();
$me = staff_auth($in, ['owner', 'manager']);

$tab = (string)($in['tab'] ?? 'need_worker');
$noWorker = "b.worker_id IS NULL AND (b.worker_name IS NULL OR b.worker_name = '')";
if ($tab === 'assigned')      { $where = "b.status = 'upcoming' AND NOT ($noWorker)"; $order = 'b.scheduled_ts ASC'; }
elseif ($tab === 'done')      { $where = "b.status IN ('completed','cancelled')";      $order = 'b.scheduled_ts DESC'; }
else                          { $where = "b.status = 'upcoming' AND $noWorker";        $order = 'b.scheduled_ts ASC'; }

$st = db()->query(
    "SELECT b.*, u.first_name, u.last_name, u.phone AS cphone,
            UNIX_TIMESTAMP(b.started_at) AS st_ts, UNIX_TIMESTAMP(b.finished_at) AS fin_ts
     FROM bookings b LEFT JOIN users u ON u.id = b.user_id
     WHERE $where ORDER BY $order LIMIT 300");

$items = [];
foreach ($st->fetchAll() as $b) {
    if (!booking_visible_to($me, $b)) continue;
    $items[] = [
        'id'             => (int)$b['id'],
        'code'           => '#BK' . (1000 + (int)$b['id']),
        'service'        => $b['service'],
        'category'       => booking_category((string)$b['service']),
        'details'        => (string)$b['details'],
        'address'        => $b['address'],
        'note'           => (string)$b['note'],
        'price'          => (int)$b['price'],
        'payment_method' => $b['payment_method'],
        'payment_status' => $b['payment_status'],
        'status'         => $b['status'],
        'scheduled_ts'   => (int)$b['scheduled_ts'],
        'worker_id'      => $b['worker_id'] === null ? 0 : (int)$b['worker_id'],
        'worker_name'    => (string)$b['worker_name'],
        'started_ts'     => $b['st_ts'] === null ? 0 : (int)$b['st_ts'],
        'finished_ts'    => $b['fin_ts'] === null ? 0 : (int)$b['fin_ts'],
        'customer_name'  => trim($b['first_name'] . ' ' . $b['last_name']),
        'customer_phone' => (string)$b['cphone'],
    ];
    if (count($items) >= 100) break;
}
respond(['ok' => true, 'items' => $items]);
