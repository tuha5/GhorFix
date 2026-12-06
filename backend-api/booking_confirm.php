<?php
// Manager / owner confirms a finished job: the booking becomes completed and rewards are paid.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/booking_lib.php';
require __DIR__ . '/payment_lib.php';
require __DIR__ . '/fcm_lib.php';
$in = input();
$me = staff_auth($in, ['owner', 'manager']);
$pdo = db();

$bid = (int)($in['booking_id'] ?? 0);
$st = $pdo->prepare('SELECT * FROM bookings WHERE id = ?');
$st->execute([$bid]);
$b = $st->fetch();
if (!$b || !booking_visible_to($me, $b)) fail('Booking not found', 404);
if ($b['status'] !== 'upcoming') fail('This booking is already closed');
if ($me['role'] === 'manager' && $b['finished_at'] === null) fail('The worker has not finished this job yet');

if (!booking_complete($pdo, $bid)) fail('This booking is already closed');

if ($b['worker_id'] !== null) {
    notify_staff($pdo, (int)$b['worker_id'], 'Job confirmed',
        booking_code($bid) . ' is marked completed. Thank you!', 'job_completed', $bid);
}
respond(['ok' => true, 'message' => booking_code($bid) . ' marked completed']);
