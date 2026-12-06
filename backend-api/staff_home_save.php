<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$type = (string)($in['type'] ?? '');
$items = $in['items'] ?? [];
if (!is_array($items)) fail('Invalid data');

function hs(string $v, int $max = 255): string { return mb_substr(trim($v), 0, $max); }
function hi($v): int { return (int)$v; }
function hb($v): int { return !empty($v) ? 1 : 0; }
function hnz(string $v): ?string { $v = trim($v); return $v === '' ? null : $v; }

$pdo->beginTransaction();
try {
    if ($type === 'banners') {
        $pdo->exec('DELETE FROM home_banners');
        $ins = $pdo->prepare('INSERT INTO home_banners (line1,line2,tag,bg_color,accent_color,target,sort_order,active,starts_at,ends_at) VALUES (?,?,?,?,?,?,?,?,?,?)');
        foreach ($items as $idx => $it) {
            $ins->execute([hs($it['line1'] ?? '', 60), hs($it['line2'] ?? '', 80), hs($it['tag'] ?? '', 30),
                hs($it['bg_color'] ?? '#312E81', 20), hs($it['accent_color'] ?? '#4F46E5', 20), hs($it['target'] ?? '', 80),
                $idx, hb($it['active'] ?? true), hnz((string)($it['starts_at'] ?? '')), hnz((string)($it['ends_at'] ?? ''))]);
        }
    } elseif ($type === 'promos') {
        $pdo->exec('DELETE FROM home_promos');
        $ins = $pdo->prepare('INSERT INTO home_promos (title,subtitle,old_price,price,ribbon,target,preset,promo_pct,terms,sort_order,active,starts_at,ends_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)');
        foreach ($items as $idx => $it) {
            $ins->execute([hs($it['title'] ?? '', 60), hs($it['subtitle'] ?? '', 80), hi($it['old_price'] ?? 0), hi($it['price'] ?? 0),
                hs($it['ribbon'] ?? '', 30), hs($it['target'] ?? '', 80), hs($it['preset'] ?? '', 30), hi($it['promo_pct'] ?? 0),
                hs($it['terms'] ?? '', 255), $idx, hb($it['active'] ?? true), hnz((string)($it['starts_at'] ?? '')), hnz((string)($it['ends_at'] ?? ''))]);
        }
    } elseif ($type === 'sections') {
        $pdo->exec('DELETE FROM home_cards');
        $pdo->exec('DELETE FROM home_sections');
        $insS = $pdo->prepare('INSERT INTO home_sections (title,see_all_target,sort_order,active) VALUES (?,?,?,?)');
        $insC = $pdo->prepare('INSERT INTO home_cards (section_id,label,badge,target,sort_order,active) VALUES (?,?,?,?,?,?)');
        foreach ($items as $sidx => $sec) {
            $insS->execute([hs($sec['title'] ?? '', 60), hs($sec['see_all_target'] ?? '', 80), $sidx, hb($sec['active'] ?? true)]);
            $sectionId = (int)$pdo->lastInsertId();
            foreach (($sec['cards'] ?? []) as $cidx => $c) {
                $insC->execute([$sectionId, hs($c['label'] ?? '', 60), hs($c['badge'] ?? '', 30), hs($c['target'] ?? '', 80), $cidx, hb($c['active'] ?? true)]);
            }
        }
    } else {
        $pdo->rollBack();
        fail('Unknown type');
    }
    $pdo->commit();
} catch (Throwable $e) {
    $pdo->rollBack();
    throw $e;
}
respond(['ok' => true]);