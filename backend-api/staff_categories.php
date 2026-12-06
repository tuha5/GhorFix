<?php
// The list of fields shown in the Register screen (no login needed)
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
input();
respond(['ok' => true, 'categories' => staff_categories()]);
