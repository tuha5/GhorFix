<?php
/**
 * Server-side port of the Android app's ServiceCatalog.java. This is the single source of
 * truth for what a booking costs — the app sends which OPTIONS the customer picked (an index
 * per section), never a price, and this file computes the total the same way the app's UI does.
 *
 * Keep this in sync by hand whenever ServiceCatalog.java changes on the Android side.
 */

// Exact prices for AC Cleaning/Maintenance/Repair items (AcServiceActivity.java). Every title here
// is unique, so the price is pinned exactly.
const SC_AC_PRICES = [
    'Basic AC Cleaning (Filter + Vent)' => 800,
    'Deep AC Cleaning (Filter + Duct)' => 1500,
    'Full AC Cleaning (Indoor + Outdoor)' => 2200,
    'Window AC Cleaning' => 700,
    'AC General Servicing' => 1000,
    'Annual Maintenance Contract (AMC)' => 5000,
    'AC Installation / Uninstallation' => 2500,
    'AC Shifting (Uninstall + Install)' => 4500,
    'Gas Refill (R22 / R410 / R32)' => 2500,
    'Not Cooling / Water Leakage' => 1200,
    'PCB / Compressor Repair' => 3500,
    'Capacitor & Fan Motor Replacement' => 1800,
];

// Pest Control & Gardening items (PestGardeningActivity.java). A few titles repeat across
// categories with different prices (the app doesn't tell the server which category was tapped),
// so each title maps to the SET of its legitimate prices; a booking must match one of them exactly.
const SC_SIZE_PRICES = [
    'Flat / Apartment' => [1200, 1000, 3500],
    'House / Duplex' => [2000, 1800],
    'Restaurant / Shop' => [3000],
    'House / Building' => [8000],
    'Bed & Mattress' => [1500],
    'Full Flat' => [3000],
    'Home Fogging' => [1200],
    'Garden & Rooftop' => [1800],
    'Home Rat Control' => [1800],
    'Godown / Shop' => [3500],
    'Monthly Garden Maintenance' => [1500],
    'Plant Care & Fertilizing' => [800],
    'Plant Pest Treatment' => [900],
    'Rooftop Garden Setup' => [8000],
    'Rooftop Garden Maintenance' => [2500],
    'Lawn Mowing & Grass Cutting' => [1200],
    'Tree Trimming' => [2000],
];

function sc_opt(float $add, float $mult = 1.0, int $discountPct = 0): array {
    return ['add' => $add, 'mult' => $mult, 'discountPct' => $discountPct];
}

/** One section = a list of options; the app sends the chosen option's index for each section. */
function sc_section(array $options): array {
    return ['options' => $options];
}

/**
 * Builds the pricing config for a service name, the same way ServiceCatalog.build() does.
 * $base is only used for AC/size-type items, and only after it's validated against the
 * whitelists above — never trusted blindly. Returns null if the name/base combination
 * isn't recognized at all.
 */
function sc_build(PDO $pdo, string $name, int $clientBase): ?array {
    // AC Cleaning/Maintenance/Repair and Pest/Garden "flat item" prices stay hardcoded for now
    // (see SC_AC_PRICES / SC_SIZE_PRICES above) -- not part of the live-editable catalog yet.
    if (array_key_exists($name, SC_AC_PRICES)) {
        if ($clientBase !== SC_AC_PRICES[$name]) return null;
        return sc_ac_units($clientBase);
    }
    if (array_key_exists($name, SC_SIZE_PRICES)) {
        if (!in_array($clientBase, SC_SIZE_PRICES[$name], true)) return null;
        return sc_property_size($clientBase);
    }

    // Everything else is a named service: its pricing lives in service_pricing, editable
    // live from MymyManager's Service Catalog screen.
    $s = $pdo->prepare('SELECT base, sections FROM service_pricing WHERE name = ? AND active = 1');
    $s->execute([$name]);
    $row = $s->fetch();
    if (!$row) return null;

    $sections = json_decode($row['sections'], true);
    if (!is_array($sections) || count($sections) === 0) return null;

    return ['base' => (int)$row['base'], 'sections' => $sections];
}

function sc_ac_units(int $base): array {
    return ['base' => $base, 'sections' => [
        sc_section([sc_opt(0, 1), sc_opt(0, 2), sc_opt(0, 3, 5), sc_opt(0, 4, 8)]),
    ]];
}
function sc_property_size(int $base): array {
    return ['base' => $base, 'sections' => [
        sc_section([sc_opt(0, 1), sc_opt(0, 1.5), sc_opt(0, 2)]),
        sc_section([sc_opt(0), sc_opt(0, 1, 10), sc_opt(0, 1, 15)]),
    ]];
}

/** Validates $selected against $config and returns the total price, or null if invalid. */
function sc_total(array $config, array $selected): ?int {
    if (count($selected) !== count($config['sections'])) return null;

    $sum = (float)$config['base'];
    $mult = 1.0;
    $discountPct = 0;

    foreach ($config['sections'] as $i => $sec) {
        $idx = $selected[$i];
        if (!is_int($idx) || $idx < 0 || $idx >= count($sec['options'])) return null;
        $opt = $sec['options'][$idx];
        $sum += $opt['add'];
        $mult *= $opt['mult'];
        $discountPct += $opt['discountPct'];
    }

    $subtotal = (int)round($sum * $mult);
    $total = (int)round($subtotal * (100 - $discountPct) / 100.0);
    return $total > 0 ? $total : null;
}
