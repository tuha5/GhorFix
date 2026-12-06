<?php
// One call that feeds the whole dashboard: who I am, numbers, unread count, what I may edit.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/booking_lib.php';
$in = input();
$me = staff_auth($in);
$pdo = db();

function one(PDO $pdo, string $sql, array $p = []): int {
    $st = $pdo->prepare($sql);
    $st->execute($p);
    return (int)$st->fetchColumn();
}

$unread = one($pdo, 'SELECT COUNT(*) FROM staff_notifications WHERE staff_id = ? AND is_read = 0', [(int)$me['id']]);

$stats = ['today' => 0, 'need_worker' => 0, 'staff_count' => 0, 'pending' => 0, 'upcoming' => 0, 'done' => 0];

if ($me['role'] === 'owner' || $me['role'] === 'manager') {
    // "Today" means today in Bangladesh, whatever time zone the server uses
    $start = (new DateTime('today', new DateTimeZone('Asia/Dhaka')))->getTimestamp();

    // Count in PHP so a manager only counts bookings of their own field
    $rows = $pdo->query("SELECT service, scheduled_ts, worker_id, worker_name FROM bookings
                         WHERE status = 'upcoming' ORDER BY scheduled_ts LIMIT 2000")->fetchAll();
    foreach ($rows as $r) {
        if (!booking_visible_to($me, $r)) continue;
        $ts = (int)$r['scheduled_ts'];
        if ($ts >= $start && $ts < $start + 86400) $stats['today']++;
        if ($r['worker_id'] === null && trim((string)$r['worker_name']) === '') $stats['need_worker']++;
    }

    if ($me['role'] === 'owner') {
        $stats['staff_count'] = one($pdo, "SELECT COUNT(*) FROM staff WHERE role <> 'owner' AND approval = 'approved' AND active = 1");
        $stats['pending']     = one($pdo, "SELECT COUNT(*) FROM staff WHERE approval = 'pending'");
    } else {
        // A manager sees the workers of their own field
        $stats['staff_count'] = one($pdo,
            "SELECT COUNT(*) FROM staff WHERE role = 'worker' AND category = ? AND approval = 'approved' AND active = 1",
            [$me['category']]);
        $stats['pending'] = one($pdo,
            "SELECT COUNT(*) FROM staff WHERE role = 'worker' AND category = ? AND approval = 'pending'",
            [$me['category']]);
    }
}

if ($me['role'] === 'worker') {
    $wid = (int)$me['id'];
    $start = (new DateTime('today', new DateTimeZone('Asia/Dhaka')))->getTimestamp();
    $stats['today'] = one($pdo,
        "SELECT COUNT(*) FROM bookings WHERE worker_id = ? AND status = 'upcoming' AND scheduled_ts >= ? AND scheduled_ts < ?",
        [$wid, $start, $start + 86400]);
    $stats['upcoming'] = one($pdo, "SELECT COUNT(*) FROM bookings WHERE worker_id = ? AND status = 'upcoming'", [$wid]);
    $stats['done']     = one($pdo, "SELECT COUNT(*) FROM bookings WHERE worker_id = ? AND status = 'completed'", [$wid]);
}

respond([
    'ok'               => true,
    'staff'            => staff_json($me),
    'unread'           => $unread,
    'stats'            => $stats,
    'can_edit_content' => staff_can_edit_content($me),
]);
