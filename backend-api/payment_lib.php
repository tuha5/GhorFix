<?php
require_once __DIR__ . '/notify_lib.php';

/** Reads one value from the app_settings table (cached for the request) */
function setting(PDO $pdo, string $key, string $default = ''): string {
    static $cache = null;
    if ($cache === null) {
        $cache = [];
        foreach ($pdo->query('SELECT k, v FROM app_settings') as $r) $cache[$r['k']] = $r['v'];
    }
    return $cache[$key] ?? $default;
}

function booking_code(int $id): string {
    return '#BK' . (1000 + $id);
}

/** Reward in taka for an order amount, from the settings. 0 if rewards are off or the order is too small. */
function reward_for(PDO $pdo, int $amount): int {
    if (setting($pdo, 'reward_enabled', '0') !== '1') return 0;
    if ($amount < (int)setting($pdo, 'reward_min_order', '0')) return 0;
    $pct = max(0, min(50, (int)setting($pdo, 'reward_pct', '0')));
    $cap = max(0, (int)setting($pdo, 'reward_cap', '0'));
    $reward = (int)floor($amount * $pct / 100);
    return $cap > 0 ? min($reward, $cap) : $reward;
}

function has_online_reward(PDO $pdo, int $userId): bool {
    $s = $pdo->prepare("SELECT 1 FROM wallet_transactions WHERE user_id = ? AND type = 'online_reward' LIMIT 1");
    $s->execute([$userId]);
    return (bool)$s->fetchColumn();
}

/** What this user would earn on this amount right now (takes "first payment only" into account) */
function reward_offer(PDO $pdo, int $userId, int $amount): int {
    $r = reward_for($pdo, $amount);
    if ($r > 0 && setting($pdo, 'reward_first_only', '1') === '1' && has_online_reward($pdo, $userId)) return 0;
    return $r;
}

/**
 * Pays the online-payment reward as wallet credit, but only when the booking is completed AND its
 * payment was verified. Safe to call many times: the same booking can never be rewarded twice.
 */
function reward_online_payment(PDO $pdo, int $bookingId): void {
    $b = $pdo->prepare(
        "SELECT user_id, price FROM bookings
         WHERE id = ? AND status = 'completed' AND payment_status = 'paid'
           AND payment_method IN ('bKash','Nagad')");
    $b->execute([$bookingId]);
    $booking = $b->fetch();
    if (!$booking) return;

    $ok = $pdo->prepare("SELECT 1 FROM payments WHERE booking_id = ? AND status = 'verified' LIMIT 1");
    $ok->execute([$bookingId]);
    if (!$ok->fetchColumn()) return;

    $userId = (int)$booking['user_id'];
    $reward = reward_offer($pdo, $userId, (int)$booking['price']);
    if ($reward <= 0) return;

        try {
        $pdo->prepare(
            "INSERT INTO wallet_transactions (user_id, amount, type, note, ref_key)
             VALUES (?, ?, 'online_reward', ?, ?)")
            ->execute([$userId, $reward, 'Online payment reward ' . booking_code($bookingId), 'pay:' . $bookingId]);
    } catch (PDOException $e) {
        if ($e->getCode() === '23000') return;      // already rewarded: no second notification
        throw $e;
    }
    notify($pdo, $userId, 'reward', 'Reward added',
           '৳' . $reward . ' was added to your wallet for ' . booking_code($bookingId) . '.', 'rw:' . $bookingId);
}