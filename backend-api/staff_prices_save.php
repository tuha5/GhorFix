<?php
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$items = $in['items'] ?? [];
if (!is_array($items)) fail('Invalid data');

function ps(string $v, int $max = 120): string { return mb_substr(trim($v), 0, $max); }

$seen = [];
foreach ($items as $it) {
    $name = ps((string)($it['name'] ?? ''));
    if ($name === '') fail('Every service needs a name');
    $key = mb_strtolower($name);
    if (isset($seen[$key])) fail('Two services have the same name: ' . $name);
    $seen[$key] = true;
}

$pdo->beginTransaction();
try {
    $pdo->exec('DELETE FROM services');
    $ins = $pdo->prepare('INSERT INTO services (name,category,price,active,sort_order) VALUES (?,?,?,?,?)');
    foreach ($items as $idx => $it) {
        $ins->execute([ps((string)($it['name'] ?? '')), ps((string)($it['category'] ?? ''), 60),
            max(0, (int)($it['price'] ?? 0)), !empty($it['active']) ? 1 : 0, $idx]);
    }
    $pdo->commit();
} catch (Throwable $e) {
    $pdo->rollBack();
    throw $e;
}
respond(['ok' => true]);
