<?php
// The worker starts or finishes one of their own jobs. Finishing notifies the manager(s) and the owner.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/booking_lib.php';
require __DIR__ . '/payment_lib.php';
require __DIR__ . '/fcm_lib.php';
$in = input();
$me = staff_auth($in, ['worker']);
$pdo = db();

$bid    = (int)($in['booking_id'] ?? 0);
$action = (string)($in['action'] ?? '');

$pdo->beginTransaction();
$st = $pdo->prepare('SELECT * FROM bookings WHERE id = ? AND worker_id = ? FOR UPDATE');
$st->execute([$bid, (int)$me['id']]);
$b = $st->fetch();
if (!$b) fail('This job is not assigned to you', 404);
if ($b['status'] !== 'upcoming') fail('This job is already closed');

if ($action === 'start') {
    if ($b['started_at'] === null) {
        $pdo->prepare('UPDATE bookings SET started_at = NOW() WHERE id = ?')->execute([$bid]);
    }
    $pdo->commit();
    respond(['ok' => true, 'message' => 'Job started']);
}

if ($action === 'finish') {
    if ($b['started_at'] === null) fail('Start the job first');
    if ($b['finished_at'] !== null) { $pdo->commit(); respond(['ok' => true, 'message' => 'Already finished']); }
    $pdo->prepare('UPDATE bookings SET finished_at = NOW() WHERE id = ?')->execute([$bid]);
    $pdo->commit();

    // Tell the managers of this field and the owner
    $code = booking_code($bid);
    $cat  = booking_category((string)$b['service']);
    $q = $pdo->prepare("SELECT id FROM staff WHERE active = 1 AND approval = 'approved'
                        AND (role = 'owner' OR (role = 'manager' AND category = ?))");
    $q->execute([$cat]);
    foreach ($q->fetchAll(PDO::FETCH_COLUMN) as $sid) {
        notify_staff($pdo, (int)$sid, 'Job finished',
            $me['name'] . ' finished ' . $code . ' · ' . $b['service'] . '. Please confirm it.', 'job_completed', $bid);
    }
    respond(['ok' => true, 'message' => 'Finished. Your manager has been notified.']);
}

fail('Unknown action');
