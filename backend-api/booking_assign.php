<?php
// Give a booking to a worker (worker_id > 0) or take the worker off (worker_id = 0).
// If the worker already has a job around that time the server answers 409; send "force": true to assign anyway.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/booking_lib.php';
require_once __DIR__ . '/payment_lib.php';
require __DIR__ . '/fcm_lib.php';
$in = input();
$me = staff_auth($in, ['owner', 'manager']);
$pdo = db();

$bid   = (int)($in['booking_id'] ?? 0);
$wid   = (int)($in['worker_id'] ?? 0);
$force = !empty($in['force']);

$pdo->beginTransaction();
$st = $pdo->prepare('SELECT * FROM bookings WHERE id = ? FOR UPDATE');   // locks the row: two managers cannot assign at once
$st->execute([$bid]);
$b = $st->fetch();
if (!$b || !booking_visible_to($me, $b)) fail('Booking not found', 404);
if ($b['status'] !== 'upcoming') fail('Only upcoming bookings can be assigned');

$oldWorker = $b['worker_id'] === null ? 0 : (int)$b['worker_id'];
$code = booking_code($bid);

if ($wid === 0) {
    $pdo->prepare("UPDATE bookings SET worker_id = NULL, worker_name = '', assigned_by = ?, assigned_at = NOW() WHERE id = ?")
        ->execute([(int)$me['id'], $bid]);
    $pdo->commit();
    if ($oldWorker) notify_staff($pdo, $oldWorker, 'Job removed', $code . ' was taken off your list', 'job_removed', $bid);
    respond(['ok' => true, 'message' => 'Worker removed']);
}

$ws = $pdo->prepare("SELECT * FROM staff WHERE id = ? AND role = 'worker' AND approval = 'approved' AND active = 1");
$ws->execute([$wid]);
$w = $ws->fetch();
if (!$w) fail('This worker is not available', 404);
if ($me['role'] === 'manager' && $w['category'] !== $me['category']) fail('You can only assign workers of your own field', 403);

if (!$force) {
    $ts = (int)$b['scheduled_ts'];
    $c = $pdo->prepare("SELECT COUNT(*) FROM bookings WHERE worker_id = ? AND status = 'upcoming' AND id <> ?
                        AND scheduled_ts BETWEEN ? AND ?");
    $c->execute([$wid, $bid, $ts - JOB_WINDOW_SECONDS + 1, $ts + JOB_WINDOW_SECONDS - 1]);
    if ((int)$c->fetchColumn() > 0) fail($w['name'] . ' already has a job around this time', 409);
}

$pdo->prepare('UPDATE bookings SET worker_id = ?, worker_name = ?, assigned_by = ?, assigned_at = NOW() WHERE id = ?')
    ->execute([$wid, $w['name'], (int)$me['id'], $bid]);
$pdo->commit();

if ($oldWorker && $oldWorker !== $wid) {
    notify_staff($pdo, $oldWorker, 'Job reassigned', $code . ' was given to someone else', 'job_removed', $bid);
}
if ($oldWorker !== $wid) {
    notify($pdo, (int)$b['user_id'], 'booking', 'Worker assigned',
           $w['name'] . ' will do your ' . $b['service'] . ' (' . $code . ') on ' . dhaka_when((int)$b['scheduled_ts']) . '.',
           'asg:' . $bid . ':' . $wid);
    notify_staff($pdo, $wid, 'New job assigned',
        $code . ' · ' . $b['service'] . ' · ' . dhaka_when((int)$b['scheduled_ts']) . ' · ' . mb_substr((string)$b['address'], 0, 60),
        'job_assigned', $bid);
}

respond(['ok' => true, 'message' => 'Assigned to ' . $w['name']]);
