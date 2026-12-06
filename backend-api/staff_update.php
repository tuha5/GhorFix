<?php
// approve / reject / activate / deactivate / reset_password for one staff member.
// Owner: anyone except the owner. Manager: only workers of their own field.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
$me = staff_auth($in, ['owner', 'manager']);
$pdo = db();

$id     = (int)($in['staff_id'] ?? 0);
$action = (string)($in['action'] ?? '');

$st = $pdo->prepare('SELECT * FROM staff WHERE id = ?');
$st->execute([$id]);
$t = $st->fetch();
if (!$t) fail('Staff member not found', 404);

if ($t['role'] === 'owner' || (int)$t['id'] === (int)$me['id']) fail('You cannot change this account', 403);
if ($me['role'] === 'manager') {
    $mine = $t['role'] === 'worker' && $me['category'] !== null && $t['category'] === $me['category'];
    if (!$mine) fail('You can only manage workers in your own field', 403);
}

/** Logs the person out of every phone and stops their notifications */
function kick(PDO $pdo, int $id): void {
    $pdo->prepare('DELETE FROM staff_tokens WHERE staff_id = ?')->execute([$id]);
    $pdo->prepare('DELETE FROM staff_devices WHERE staff_id = ?')->execute([$id]);
}

switch ($action) {
    case 'approve':
        $pdo->prepare("UPDATE staff SET approval = 'approved', active = 1 WHERE id = ?")->execute([$id]);
        $msg = $t['name'] . ' approved';
        break;
    case 'reject':
        $pdo->prepare("UPDATE staff SET approval = 'rejected' WHERE id = ?")->execute([$id]);
        kick($pdo, $id);
        $msg = $t['name'] . ' rejected';
        break;
    case 'deactivate':
        $pdo->prepare('UPDATE staff SET active = 0 WHERE id = ?')->execute([$id]);
        kick($pdo, $id);
        $msg = $t['name'] . ' switched off';
        break;
    case 'activate':
        $pdo->prepare('UPDATE staff SET active = 1 WHERE id = ?')->execute([$id]);
        $msg = $t['name'] . ' switched on';
        break;
    case 'reset_password':
        $pw = trim((string)($in['new_password'] ?? ''));
        if (strlen($pw) < 8 || strlen($pw) > 100) fail('Password must be 8 to 100 characters');
        $pdo->prepare('UPDATE staff SET password_hash = ?, failed_attempts = 0, locked_until = NULL WHERE id = ?')
            ->execute([password_hash($pw, PASSWORD_DEFAULT), $id]);
        kick($pdo, $id);
        $msg = 'New password saved for ' . $t['name'];
        break;
    default:
        fail('Unknown action');
}

respond(['ok' => true, 'message' => $msg]);
