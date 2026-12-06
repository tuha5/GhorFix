<?php
// The app calls this when it opens, to check the saved login is still valid and the role is current.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
$me = staff_auth($in);
respond(['ok' => true, 'staff' => staff_json($me)]);
