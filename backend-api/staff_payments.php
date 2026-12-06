<?php
// Owner only. tab = pending (to verify) | waiting (booked, no transaction ID yet) | recent (decisions)
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/payment_lib.php';
$in = input();
$me = staff_auth($in, ['owner']);
$pdo = db();

$tab = (string)($in['tab'] ?? 'pending');
$items = [];

if ($tab === 'waiting') {
    $rows = $pdo->query(
        "SELECT b.id, b.service, b.price, b.payment_method, UNIX_TIMESTAMP(b.created_at) AS ts,
                u.first_name, u.last_name, u.phone
         FROM bookings b JOIN users u ON u.id = b.user_id
         WHERE b.payment_status = 'due' AND b.status <> 'cancelled' AND b.payment_method IN ('bKash','Nagad')
           AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.booking_id = b.id AND p.status = 'pending')
         ORDER BY b.id DESC LIMIT 50")->fetchAll();
    foreach ($rows as $r) {
        $items[] = [
            'id' => (int)$r['id'], 'code' => booking_code((int)$r['id']), 'service' => $r['service'],
            'customer' => trim($r['first_name'] . ' ' . $r['last_name']), 'phone' => $r['phone'],
            'method' => strtolower($r['payment_method']), 'amount' => (int)$r['price'],
            'txn_id' => '', 'sender_phone' => '', 'ts' => (int)$r['ts'], 'status' => 'waiting', 'reason' => '',
        ];
    }
} else {
    $cond = $tab === 'recent' ? "p.status <> 'pending' ORDER BY p.id DESC LIMIT 30" : "p.status = 'pending' ORDER BY p.id";
    $rows = $pdo->query(
        "SELECT p.id, p.booking_id, p.method, p.amount, p.txn_id, p.sender_phone, p.status, p.reject_reason,
                UNIX_TIMESTAMP(p.created_at) AS ts, b.service, u.first_name, u.last_name, u.phone
         FROM payments p JOIN bookings b ON b.id = p.booking_id JOIN users u ON u.id = p.user_id
         WHERE $cond")->fetchAll();
    foreach ($rows as $r) {
        $items[] = [
            'id' => (int)$r['id'], 'code' => booking_code((int)$r['booking_id']), 'service' => $r['service'],
            'customer' => trim($r['first_name'] . ' ' . $r['last_name']), 'phone' => $r['phone'],
            'method' => $r['method'], 'amount' => (int)$r['amount'], 'txn_id' => $r['txn_id'],
            'sender_phone' => $r['sender_phone'], 'ts' => (int)$r['ts'], 'status' => $r['status'],
            'reason' => (string)$r['reject_reason'],
        ];
    }
}
respond(['ok' => true, 'items' => $items]);
