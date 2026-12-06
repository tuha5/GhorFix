<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$banners = $pdo->query('SELECT line1,line2,tag,bg_color,accent_color,target,active,starts_at,ends_at FROM home_banners ORDER BY sort_order,id')->fetchAll();
$promos  = $pdo->query('SELECT title,subtitle,old_price,price,ribbon,target,preset,promo_pct,terms,active,starts_at,ends_at FROM home_promos ORDER BY sort_order,id')->fetchAll();
$sections = $pdo->query('SELECT id,title,see_all_target,active FROM home_sections ORDER BY sort_order,id')->fetchAll();
$cards = $pdo->query('SELECT section_id,label,badge,target,active FROM home_cards ORDER BY sort_order,id')->fetchAll();

foreach ($sections as &$s) {
    $sectionCards = [];
    foreach ($cards as $c) {
        if ((int)$c['section_id'] === (int)$s['id']) $sectionCards[] = $c;
    }
    $s['cards'] = $sectionCards;
    unset($s['id']);
}
unset($s);   // break the reference now that the loop is done
respond(['ok' => true, 'banners' => $banners, 'promos' => $promos, 'sections' => $sections]);