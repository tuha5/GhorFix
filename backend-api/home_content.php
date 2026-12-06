<?php
require __DIR__ . '/config.php';
$in = input();
$pdo = db();

// Offer windows are written in Bangladesh time, whatever time zone the server uses
$now = (new DateTime('now', new DateTimeZone('Asia/Dhaka')))->format('Y-m-d H:i:s');
$live = 'active = 1 AND (starts_at IS NULL OR starts_at <= ?) AND (ends_at IS NULL OR ends_at > ?)';

function rows(PDO $pdo, string $sql, array $params = []): array {
    $st = $pdo->prepare($sql);
    $st->execute($params);
    return $st->fetchAll();
}

$banners = array_map(function ($b) {
    return [
        'line1' => $b['line1'], 'line2' => $b['line2'], 'tag' => $b['tag'],
        'bg' => $b['bg_color'], 'accent' => $b['accent_color'], 'target' => $b['target'],
    ];
}, rows($pdo, "SELECT * FROM home_banners WHERE $live ORDER BY sort_order, id", [$now, $now]));

$promos = array_map(function ($p) {
    return [
        'title' => $p['title'], 'subtitle' => $p['subtitle'],
        'old_price' => (int)$p['old_price'], 'price' => (int)$p['price'],
        'ribbon' => $p['ribbon'], 'target' => $p['target'], 'preset' => $p['preset'],
        'promo_pct' => (int)$p['promo_pct'], 'terms' => $p['terms'],
    ];
}, rows($pdo, "SELECT * FROM home_promos WHERE $live ORDER BY sort_order, id", [$now, $now]));

$cardsBySection = [];
foreach (rows($pdo, 'SELECT * FROM home_cards WHERE active = 1 ORDER BY sort_order, id') as $c) {
    $cardsBySection[(int)$c['section_id']][] = [
        'label' => $c['label'], 'badge' => $c['badge'], 'target' => $c['target'],
    ];
}

$sections = [];
foreach (rows($pdo, 'SELECT * FROM home_sections WHERE active = 1 ORDER BY sort_order, id') as $s) {
    $cards = $cardsBySection[(int)$s['id']] ?? [];
    if (!$cards) continue;                       // never show an empty section
    $sections[] = ['title' => $s['title'], 'see_all' => $s['see_all_target'], 'cards' => $cards];
}

$content = ['banners' => $banners, 'promos' => $promos, 'sections' => $sections];
$version = md5(json_encode($content, JSON_UNESCAPED_UNICODE));

// The app sends the version it already has, so unchanged content costs almost no data
if (($in['if_version'] ?? '') === $version) {
    respond(['ok' => true, 'unchanged' => true, 'version' => $version]);
}
respond(['ok' => true, 'version' => $version] + $content);