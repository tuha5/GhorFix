<?php
require __DIR__ . '/config.php';
require __DIR__ . '/payment_lib.php';
$in = input();
$userId = auth_user($in);
$pdo = db();

$st = $pdo->prepare(
    "SELECT b.id, b.service, b.price, b.payment_method, b.status,
            (SELECT p.status FROM payments p WHERE p.booking_id = b.id ORDER BY p.id DESC LIMIT 1) AS pstate,
            (SELECT p.reject_reason FROM payments p WHERE p.booking_id = b.id ORDER BY p.id DESC LIMIT 1) AS reason
     FROM bookings b
     WHERE b.user_id = ? AND b.payment_status = 'due' AND b.status <> 'cancelled'
       AND (b.payment_method IN ('bKash','Nagad') OR b.status = 'completed')
     ORDER BY b.id DESC LIMIT 50");
$st->execute([$userId]);

$items = [];
foreach ($st->fetchAll() as $r) {
    $items[] = [
        'booking_id'    => (int)$r['id'],
        'code'          => booking_code((int)$r['id']),
        'service'       => $r['service'],
        'amount'        => (int)$r['price'],
        'method'        => $r['payment_method'],
        'state'         => $r['pstate'] === null ? 'none' : ($r['pstate'] === 'rejected' ? 'rejected' : 'pending'),
        'reject_reason' => $r['reason'] ?? '',
    ];
}
respond(['ok' => true, 'items' => $items]);