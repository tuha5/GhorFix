<?php
require __DIR__ . '/config.php';
require __DIR__ . '/payment_lib.php';

// This is a web page, not JSON like the other files
header('Content-Type: text/html; charset=utf-8');
header('X-Frame-Options: DENY');
header('Cache-Control: no-store');

session_set_cookie_params(['httponly' => true, 'secure' => !empty($_SERVER['HTTPS']), 'samesite' => 'Strict']);
session_start();

function h($v): string { return htmlspecialchars((string)$v, ENT_QUOTES, 'UTF-8'); }

// ---------------------------------------------------------------- login
if (isset($_POST['logout'])) { $_SESSION = []; session_destroy(); header('Location: ' . strtok($_SERVER['REQUEST_URI'], '?')); exit; }

if (empty($_SESSION['admin'])) {
    $error = '';
    if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['key'])) {
        usleep(800000);                                   // slows down password guessing
        if (hash_equals(ADMIN_KEY, (string)$_POST['key'])) {
            session_regenerate_id(true);
            $_SESSION['admin'] = true;
            $_SESSION['csrf'] = bin2hex(random_bytes(16));
            header('Location: ' . strtok($_SERVER['REQUEST_URI'], '?'));
            exit;
        }
        $error = 'Wrong key';
    }
    echo '<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">'
       . '<title>Admin</title><body style="font-family:sans-serif;max-width:320px;margin:80px auto">'
       . '<h3>Payments admin</h3><form method="post"><input type="password" name="key" placeholder="Admin key" '
       . 'style="width:100%;padding:10px;margin-bottom:10px" autofocus>'
       . '<button style="padding:10px 18px">Log in</button></form>'
       . ($error ? '<p style="color:#b91c1c">' . h($error) . '</p>' : '') . '</body>';
    exit;
}

$pdo = db();
$notice = '';

// ---------------------------------------------------------------- actions
if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['action'])) {
    if (!hash_equals($_SESSION['csrf'], (string)($_POST['csrf'] ?? ''))) { http_response_code(403); exit('Bad request'); }

    $pid = (int)($_POST['payment_id'] ?? 0);
    $pdo->beginTransaction();
    $st = $pdo->prepare('SELECT * FROM payments WHERE id = ? FOR UPDATE');
    $st->execute([$pid]);
    $p = $st->fetch();

    if (!$p || $p['status'] !== 'pending') {
        $pdo->rollBack();
        $notice = 'That payment was already handled.';
    } elseif ($_POST['action'] === 'verify') {
        $pdo->prepare("UPDATE payments SET status = 'verified', verified_at = NOW() WHERE id = ?")->execute([$pid]);
        $pdo->prepare("UPDATE bookings SET payment_status = 'paid' WHERE id = ? AND payment_status = 'due'")
            ->execute([(int)$p['booking_id']]);
        $pdo->commit();
        reward_online_payment($pdo, (int)$p['booking_id']);   // pays the reward now if the job is already completed
        notify($pdo, (int)$p['user_id'], 'payment', 'Payment verified',
       'We received ৳' . (int)$p['amount'] . ' for ' . booking_code((int)$p['booking_id']) . '.', 'payv:' . $pid);
    } else {
        $reason = trim((string)($_POST['reason'] ?? ''));
        if ($reason === '') $reason = 'We could not find this payment';
        $pdo->prepare("UPDATE payments SET status = 'rejected', reject_reason = ? WHERE id = ?")
            ->execute([mb_substr($reason, 0, 120), $pid]);
        $pdo->commit();
        notify($pdo, (int)$p['user_id'], 'payment', 'Payment not accepted',
       booking_code((int)$p['booking_id']) . ': ' . $reason . '. Open Outstanding Payment to pay again.', 'payr:' . $pid);
    }
}

// ---------------------------------------------------------------- data
$pending = $pdo->query(
    "SELECT p.*, b.service, b.status AS bstatus, u.first_name, u.last_name, u.phone
     FROM payments p JOIN bookings b ON b.id = p.booking_id JOIN users u ON u.id = p.user_id
     WHERE p.status = 'pending' ORDER BY p.id")->fetchAll();

$waiting = $pdo->query(
    "SELECT b.id, b.service, b.price, b.payment_method, b.created_at, u.phone
     FROM bookings b JOIN users u ON u.id = b.user_id
     WHERE b.payment_status = 'due' AND b.status <> 'cancelled' AND b.payment_method IN ('bKash','Nagad')
       AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.booking_id = b.id AND p.status = 'pending')
     ORDER BY b.id DESC LIMIT 30")->fetchAll();

$recent = $pdo->query(
    "SELECT p.*, u.phone FROM payments p JOIN users u ON u.id = p.user_id
     WHERE p.status <> 'pending' ORDER BY p.id DESC LIMIT 20")->fetchAll();

?>
<!doctype html>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Payments admin</title>
<style>
 body{font-family:system-ui,sans-serif;margin:0;background:#f8fafc;color:#0f172a}
 .wrap{max-width:980px;margin:0 auto;padding:16px}
 h2{margin:24px 0 8px} table{width:100%;border-collapse:collapse;background:#fff;border-radius:8px;overflow:hidden}
 th,td{padding:8px 10px;border-bottom:1px solid #e2e8f0;text-align:left;font-size:14px;vertical-align:top}
 th{background:#eef2ff} .mono{font-family:monospace;font-weight:bold}
 button{padding:6px 12px;border:0;border-radius:6px;cursor:pointer;color:#fff}
 .ok{background:#16a34a}.no{background:#dc2626}
 .notice{background:#e0e7ff;padding:10px;border-radius:8px;margin-top:12px}
 .tag{padding:2px 8px;border-radius:10px;font-size:12px;color:#fff}
 .verified{background:#16a34a}.rejected{background:#dc2626}
 input[name=reason]{padding:6px;width:170px}
</style>
<div class="wrap">
 <form method="post" style="float:right"><button name="logout" style="background:#64748b">Log out</button></form>
 <h1>Payments admin</h1>
 <?php if ($notice): ?><div class="notice"><?= h($notice) ?></div><?php endif; ?>

 <h2>To verify (<?= count($pending) ?>)</h2>
 <p style="color:#64748b;font-size:13px">Open your bKash / Nagad app, find the transaction ID, and check that the
 <b>amount</b> and <b>sender number</b> match before you verify.</p>
 <table>
  <tr><th>Time</th><th>Booking</th><th>Customer</th><th>Method</th><th>Amount</th><th>Transaction ID</th><th>Paid from</th><th></th></tr>
  <?php foreach ($pending as $p): ?>
  <tr>
   <td><?= h($p['created_at']) ?></td>
   <td><?= h(booking_code((int)$p['booking_id'])) ?><br><small><?= h($p['service']) ?></small></td>
   <td><?= h(trim($p['first_name'] . ' ' . $p['last_name'])) ?><br><small><?= h($p['phone']) ?></small></td>
   <td><?= h(strtoupper($p['method'])) ?></td>
   <td><b>৳<?= (int)$p['amount'] ?></b></td>
   <td class="mono"><?= h($p['txn_id']) ?></td>
   <td><?= h($p['sender_phone']) ?></td>
   <td>
    <form method="post" style="margin-bottom:6px">
     <input type="hidden" name="csrf" value="<?= h($_SESSION['csrf']) ?>">
     <input type="hidden" name="payment_id" value="<?= (int)$p['id'] ?>">
     <button class="ok" name="action" value="verify">Verify</button>
    </form>
    <form method="post">
     <input type="hidden" name="csrf" value="<?= h($_SESSION['csrf']) ?>">
     <input type="hidden" name="payment_id" value="<?= (int)$p['id'] ?>">
     <input name="reason" placeholder="Reason (shown to user)" maxlength="120">
     <button class="no" name="action" value="reject">Reject</button>
    </form>
   </td>
  </tr>
  <?php endforeach; if (!$pending): ?><tr><td colspan="8">Nothing waiting.</td></tr><?php endif; ?>
 </table>

 <h2>Booked, but no transaction ID yet</h2>
 <table>
  <tr><th>Booking</th><th>Service</th><th>Method</th><th>Amount</th><th>Phone</th><th>Booked at</th></tr>
  <?php foreach ($waiting as $w): ?>
  <tr><td><?= h(booking_code((int)$w['id'])) ?></td><td><?= h($w['service']) ?></td><td><?= h($w['payment_method']) ?></td>
      <td>৳<?= (int)$w['price'] ?></td><td><?= h($w['phone']) ?></td><td><?= h($w['created_at']) ?></td></tr>
  <?php endforeach; if (!$waiting): ?><tr><td colspan="6">None.</td></tr><?php endif; ?>
 </table>

 <h2>Recent decisions</h2>
 <table>
  <tr><th>Time</th><th>Booking</th><th>Method</th><th>Amount</th><th>Transaction ID</th><th>Result</th></tr>
  <?php foreach ($recent as $r): ?>
  <tr><td><?= h($r['created_at']) ?></td><td><?= h(booking_code((int)$r['booking_id'])) ?></td>
      <td><?= h(strtoupper($r['method'])) ?></td><td>৳<?= (int)$r['amount'] ?></td><td class="mono"><?= h($r['txn_id']) ?></td>
      <td><span class="tag <?= h($r['status']) ?>"><?= h($r['status']) ?></span> <?= h($r['reject_reason'] ?? '') ?></td></tr>
  <?php endforeach; if (!$recent): ?><tr><td colspan="6">No decisions yet.</td></tr><?php endif; ?>
 </table>
</div>