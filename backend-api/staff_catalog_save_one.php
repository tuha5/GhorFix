<?php
// Owner-only: create or update ONE service's full pricing config (name is the key).
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
$in = input();
staff_auth($in, ['owner']);
$pdo = db();

$name = trim((string)($in['name'] ?? ''));
$base = (int)($in['base'] ?? 0);
$active = !empty($in['active']) ? 1 : 0;
$sections = $in['sections'] ?? null;

if ($name === '' || mb_strlen($name) > 120) fail('Enter a service name');
if (!is_array($sections) || count($sections) === 0) fail('Add at least one section');

foreach ($sections as $sec) {
    if (!is_array($sec) || empty($sec['title'])) fail('Every section needs a title');
    $opts = $sec['options'] ?? [];
    if (!is_array($opts) || count($opts) === 0) fail('Section "' . $sec['title'] . '" needs at least one option');
    foreach ($opts as $o) {
        if (!is_array($o) || !isset($o['label']) || trim((string)$o['label']) === '') {
            fail('Every option needs a label');
        }
    }
}

// Store only the fields the pricing engine and app actually use, with safe types/bounds.
$cleanSections = [];
foreach ($sections as $sec) {
    $cleanOpts = [];
    foreach ($sec['options'] as $o) {
        $cleanOpts[] = [
            'label' => mb_substr(trim((string)$o['label']), 0, 60),
            'add' => max(0, (int)($o['add'] ?? 0)),
            'mult' => max(0.1, (float)($o['mult'] ?? 1)),
            'discountPct' => max(0, min(100, (int)($o['discountPct'] ?? 0))),
            'badge' => !empty($o['badge']) ? mb_substr(trim((string)$o['badge']), 0, 20) : null,
        ];
    }
    $cleanSections[] = [
        'title' => mb_substr(trim((string)$sec['title']), 0, 60),
        'hint' => !empty($sec['hint']) ? mb_substr(trim((string)$sec['hint']), 0, 120) : null,
        'cards' => !empty($sec['cards']),
        'options' => $cleanOpts,
    ];
}

$json = json_encode($cleanSections);
if ($json === false) fail('Could not save this data');

$stmt = $pdo->prepare(
    'INSERT INTO service_pricing (name, base, sections, active)
     VALUES (?, ?, ?, ?)
     ON DUPLICATE KEY UPDATE base = VALUES(base), sections = VALUES(sections), active = VALUES(active)');
$stmt->execute([$name, $base, $json, $active]);

respond(['ok' => true]);
