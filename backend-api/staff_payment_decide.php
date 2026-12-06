<?php
// Owner only. Same rules as the old admin_payments.php web page: verify or reject one pending payment.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/payment_lib.php';
$in = input();
$me = staff_auth($in, ['owner']);
$pdo = db();

$pid    = (int)($in['payment_id'] ?? 0);
$action = (string)($in['action'] ?? '');
if (!in_array($action, ['verify', 'reject'], true)) fail('Unknown action');

$pdo->beginTransaction();
$st = $pdo->prepare('SELECT * FROM payments WHERE id = ? FOR UPDATE');
$st->execute([$pid]);
$p = $st->fetch();
if (!$p || $p['status'] !== 'pending') {
    $pdo->rollBack();
    fail('That payment was already handled', 409);
}

if ($action === 'verify') {
    $pdo->prepare("UPDATE payments SET status = 'verified', verified_at = NOW() WHERE id = ?")->execute([$pid]);
    $pdo->prepare("UPDATE bookings SET payment_status = 'paid' WHERE id = ? AND payment_status = 'due'")
        ->execute([(int)$p['booking_id']]);
    $pdo->commit();
    notify($pdo, (int)$p['user_id'], 'payment', 'Payment verified',
           'We received ৳' . (int)$p['amount'] . ' for ' . booking_code((int)$p['booking_id']) . '.', 'payv:' . $pid);
    reward_online_payment($pdo, (int)$p['booking_id']);   // pays the reward now if the job is already completed
    respond(['ok' => true, 'message' => 'Verified ' . booking_code((int)$p['booking_id'])]);
}

$reason = trim((string)($in['reason'] ?? ''));
if ($reason === '') $reason = 'We could not find this payment';
$pdo->prepare("UPDATE payments SET status = 'rejected', reject_reason = ? WHERE id = ?")
    ->execute([mb_substr($reason, 0, 120), $pid]);
$pdo->commit();
notify($pdo, (int)$p['user_id'], 'payment', 'Payment not accepted',
       booking_code((int)$p['booking_id']) . ': ' . mb_substr($reason, 0, 120) . '. Open Outstanding Payment to pay again.', 'payr:' . $pid);
respond(['ok' => true, 'message' => 'Rejected ' . booking_code((int)$p['booking_id'])]);
