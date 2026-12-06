<?php
require __DIR__ . '/config.php';

header('Content-Type: text/html; charset=utf-8');
header('X-Frame-Options: DENY');
header('Cache-Control: no-store');
session_set_cookie_params(['httponly' => true, 'secure' => !empty($_SERVER['HTTPS']), 'samesite' => 'Strict']);
session_start();

function h($v): string { return htmlspecialchars((string)$v, ENT_QUOTES, 'UTF-8'); }

if (isset($_POST['logout'])) { $_SESSION = []; session_destroy(); header('Location: ' . strtok($_SERVER['REQUEST_URI'], '?')); exit; }

if (empty($_SESSION['admin'])) {
    $error = '';
    if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['key'])) {
        usleep(800000);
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
       . '<h3>Password resets</h3><form method="post"><input type="password" name="key" placeholder="Admin key" '
       . 'style="width:100%;padding:10px;margin-bottom:10px" autofocus><button style="padding:10px 18px">Log in</button></form>'
       . ($error ? '<p style="color:#b91c1c">' . h($error) . '</p>' : '') . '</body>';
    exit;
}

$pdo = db();
$notice = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'issue') {
    if (!hash_equals($_SESSION['csrf'], (string)($_POST['csrf'] ?? ''))) { http_response_code(403); exit('Bad request'); }
    $id = (int)($_POST['reset_id'] ?? 0);
    $st = $pdo->prepare("SELECT phone FROM password_resets WHERE id = ? AND status IN ('requested','code_issued')");
    $st->execute([$id]);
    $phone = $st->fetchColumn();
    if ($phone) {
        $code = (string)random_int(100000, 999999);
        $pdo->prepare("UPDATE password_resets SET code_hash = ?, status = 'code_issued', attempts = 0,
                       expires_at = DATE_ADD(NOW(), INTERVAL 30 MINUTE) WHERE id = ?")
            ->execute([password_hash($code, PASSWORD_DEFAULT), $id]);
        // Shown once only. Only the hash is stored.
        $notice = 'Code for ' . $phone . ': ' . $code . '  (valid for 30 minutes). Give it to the user.';
    }
}

$rows = $pdo->query(
    "SELECT r.*, u.first_name, u.last_name FROM password_resets r JOIN users u ON u.id = r.user_id
     ORDER BY r.id DESC LIMIT 30")->fetchAll();
?>
<!doctype html>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Password resets</title>
<style>
 body{font-family:system-ui,sans-serif;margin:0;background:#f8fafc;color:#0f172a}
 .wrap{max-width:900px;margin:0 auto;padding:16px}
 table{width:100%;border-collapse:collapse;background:#fff;border-radius:8px;overflow:hidden}
 th,td{padding:8px 10px;border-bottom:1px solid #e2e8f0;text-align:left;font-size:14px}
 th{background:#eef2ff} button{padding:6px 12px;border:0;border-radius:6px;background:#4f46e5;color:#fff;cursor:pointer}
 .notice{background:#fef3c7;padding:14px;border-radius:8px;margin:12px 0;font-size:18px;font-weight:bold}
</style>
<div class="wrap">
 <form method="post" style="float:right"><button name="logout" style="background:#64748b">Log out</button></form>
 <h1>Password reset requests</h1>
 <p style="color:#64748b;font-size:13px">Before giving a code, confirm it is really the owner: call the number back
 and ask something only they would know (for example their last booking).</p>
 <?php if ($notice): ?><div class="notice"><?= h($notice) ?></div><?php endif; ?>
 <table>
  <tr><th>Time</th><th>Name</th><th>Phone</th><th>Status</th><th></th></tr>
  <?php foreach ($rows as $r): ?>
  <tr><td><?= h($r['created_at']) ?></td><td><?= h(trim($r['first_name'] . ' ' . $r['last_name'])) ?></td>
   <td><?= h($r['phone']) ?></td><td><?= h($r['status']) ?></td>
   <td><?php if (in_array($r['status'], ['requested', 'code_issued'], true)): ?>
    <form method="post"><input type="hidden" name="csrf" value="<?= h($_SESSION['csrf']) ?>">
     <input type="hidden" name="reset_id" value="<?= (int)$r['id'] ?>">
     <button name="action" value="issue"><?= $r['status'] === 'requested' ? 'Generate code' : 'New code' ?></button></form>
   <?php endif; ?></td></tr>
  <?php endforeach; if (!$rows): ?><tr><td colspan="5">No requests.</td></tr><?php endif; ?>
 </table>
</div>