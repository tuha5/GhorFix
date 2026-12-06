<?php
// Owner setup page. Use it ONCE to create the owner, or any time you forget the owner login
// (it then RESETS the owner's number and password). Needs ADMIN_KEY from config.php.
// When you are finished, DELETE this file from the server.
require __DIR__ . '/config.php';
header('Content-Type: text/html; charset=utf-8');
header('Cache-Control: no-store');
header('X-Frame-Options: DENY');

function h($v): string { return htmlspecialchars((string)$v, ENT_QUOTES, 'UTF-8'); }
function page(string $body): void {
    echo '<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">'
       . '<title>Owner setup</title><body style="font-family:sans-serif;max-width:340px;margin:50px auto;line-height:1.4">'
       . $body . '</body>';
    exit;
}

if (strlen(ADMIN_KEY) < 20 || ADMIN_KEY === 'PUT_A_LONG_RANDOM_STRING_HERE') {
    page('<h3>Set ADMIN_KEY first</h3><p>Open config.php on the server and replace the ADMIN_KEY value with a long '
       . 'random secret (20+ characters). Then reload this page.</p>');
}

$pdo = db();
$ownerId = (int)$pdo->query("SELECT id FROM staff WHERE role = 'owner' LIMIT 1")->fetchColumn();
$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    usleep(800000);
    $name  = trim((string)($_POST['name'] ?? ''));
    $phone = normalize_phone((string)($_POST['phone'] ?? ''));
    $pass  = trim((string)($_POST['password'] ?? ''));   // spaces at the ends are removed, same as the app

    if (!hash_equals(ADMIN_KEY, (string)($_POST['key'] ?? ''))) $error = 'Wrong admin key';
    elseif ($name === '' || mb_strlen($name) > 80)              $error = 'Enter the owner name';
    elseif ($phone === null)                                    $error = 'Enter a valid mobile number, like 017XXXXXXXX';
    elseif (strlen($pass) < 8 || strlen($pass) > 100)           $error = 'Password must be 8 to 100 characters';
    else {
        $other = $pdo->prepare('SELECT id FROM staff WHERE phone = ? AND id <> ?');
        $other->execute([$phone, $ownerId]);
        if ($other->fetch()) {
            $error = 'This number belongs to another staff account. Use a different number.';
        } else {
            $hash = password_hash($pass, PASSWORD_DEFAULT);
            if ($ownerId) {
                $pdo->prepare("UPDATE staff SET name = ?, phone = ?, password_hash = ?, approval = 'approved',
                               active = 1, failed_attempts = 0, locked_until = NULL WHERE id = ?")
                    ->execute([$name, $phone, $hash, $ownerId]);
                $pdo->prepare('DELETE FROM staff_tokens WHERE staff_id = ?')->execute([$ownerId]);   // log out old phones
            } else {
                $pdo->prepare("INSERT INTO staff (name, phone, password_hash, role, approval, active)
                               VALUES (?, ?, ?, 'owner', 'approved', 1)")->execute([$name, $phone, $hash]);
            }
            page('<h3>Done</h3><p>In the app choose <b>Owner</b> and log in with:</p>'
               . '<p>Number: <b>' . h($phone) . '</b><br>Password: the one you just typed.</p>'
               . '<p><b>Now delete create_owner.php from the server.</b></p>');
        }
    }
}

$f = 'width:100%;padding:10px;margin-bottom:8px;box-sizing:border-box';
page('<h3>' . ($ownerId ? 'Reset the owner login' : 'Create the owner account') . '</h3>'
   . '<p style="color:#555;font-size:14px">' . ($ownerId
        ? 'An owner already exists. Saving here replaces the owner\'s number and password.'
        : 'This is the only owner account. The app cannot create it.') . '</p>'
   . '<form method="post">'
   . '<input type="password" name="key" placeholder="ADMIN_KEY from config.php" style="' . $f . '">'
   . '<input name="name" placeholder="Owner name" style="' . $f . '">'
   . '<input name="phone" placeholder="Owner mobile 01XXXXXXXXX" style="' . $f . '">'
   . '<input type="text" name="password" placeholder="Owner password (8+ characters)" style="' . $f . '">'
   . '<button style="padding:10px 18px">' . ($ownerId ? 'Save owner login' : 'Create owner') . '</button></form>'
   . ($error ? '<p style="color:#b91c1c">' . h($error) . '</p>' : ''));
