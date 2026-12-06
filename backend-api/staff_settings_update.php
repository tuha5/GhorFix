<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$upd = $pdo->prepare('UPDATE app_settings SET v = ? WHERE k = ?');
foreach (['reward_enabled', 'reward_pct', 'reward_cap', 'reward_min_order', 'reward_first_only'] as $k) {
    if (!array_key_exists($k, $in)) continue;
    $v = (string)$in[$k];
    if ($k === 'reward_pct') $v = (string)max(0, min(50, (int)$v));
    elseif ($k === 'reward_cap' || $k === 'reward_min_order') $v = (string)max(0, (int)$v);
    else $v = ((int)$v) ? '1' : '0';
    $upd->execute([$v, $k]);
}

$methods = $in['methods'] ?? [];
if (is_array($methods)) {
    // Cash and Card are not editable here on purpose: Cash needs no number, Card isn't built yet
    $mupd = $pdo->prepare("UPDATE payment_methods SET enabled=?, account_number=?, account_type=? WHERE code=? AND code IN ('bkash','nagad')");
    foreach ($methods as $m) {
        $code = (string)($m['code'] ?? '');
        if (!in_array($code, ['bkash', 'nagad'], true)) continue;
        $num = trim((string)($m['account_number'] ?? ''));
        $mupd->execute([!empty($m['enabled']) ? 1 : 0, $num === '' ? null : $num,
            trim((string)($m['account_type'] ?? 'Personal')), $code]);
    }
}
respond(['ok' => true]);