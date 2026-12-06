<?php
/** The authoritative price for a service, or null if it's unknown, inactive, or not priced yet. */
function service_price(PDO $pdo, string $service): ?int {
    $s = $pdo->prepare('SELECT price FROM services WHERE LOWER(name) = LOWER(?) AND active = 1');
    $s->execute([trim($service)]);
    $row = $s->fetch();
    if (!$row) return null;
    $price = (int)$row['price'];
    return $price > 0 ? $price : null;    // price 0 = not configured yet by the owner
}
