<?php
/** Shared helpers for the staff booking screens. Needs config.php loaded first. */

/** A worker counts as busy if they already have a job within this many seconds of the new one (3 hours) */
const JOB_WINDOW_SECONDS = 10800;

/**
 * Which field a booking belongs to, from the service name (same keywords the customer app uses).
 * Returns '' when nothing matches. This is replaced by a real services table in the prices step.
 */
function booking_category(string $service): string {
    $n = mb_strtolower($service);
    $has = function (array $words) use ($n): bool {
        $re = '/\b(' . implode('|', array_map(function ($w) { return preg_quote($w, '/'); }, $words)) . ')/u';
        return (bool)preg_match($re, $n);
    };
    if ($has(['doctor', 'lab test', 'nursing', 'physio', 'immunity'])) return 'Health at Home';
    if ($has(['pest', 'garden', 'termite', 'cockroach', 'bed bug', 'rodent', 'mosquito', 'lawn'])) return 'Pest & Gardening';
    if (preg_match('/\bac\b/u', $n) || $has(['air condition', 'ac servic'])) return 'AC Service';
    if ($has(['handyman', 'electrician', 'plumber', 'painting', 'carpenter', 'washing machine', 'cctv', 'ips', 'water pump', 'tiles', 'glass', 'wi-fi'])) return 'Handyman';
    if ($has(['home cleaning', 'furniture', 'curtain', 'carpet', 'deep cleaning', 'shoe'])) return 'Home Cleaning';
    if ($has(['dry cleaning', 'laundry', 'wash', 'iron', 'clothes'])) return 'Laundry';
    return '';
}

/** Owner sees every booking. A manager sees only bookings of their own field. */
function booking_visible_to(array $me, array $b): bool {
    if ($me['role'] === 'owner') return true;
    $cat = booking_category((string)$b['service']);
    return $cat !== '' && $cat === (string)$me['category'];
}

function dhaka_when(int $ts): string {
    $d = new DateTime('@' . $ts);
    $d->setTimezone(new DateTimeZone('Asia/Dhaka'));
    return $d->format('D, j M') . ' · ' . $d->format('g:i A');
}

/**
 * Marks an upcoming booking completed. Same steps as admin_complete_booking.php:
 * cash becomes paid, the referral bonus and the pay-online reward are paid out.
 * Returns false if the booking is not upcoming any more.
 */
function booking_complete(PDO $pdo, int $id): bool {
    require_once __DIR__ . '/referral_lib.php';
    require_once __DIR__ . '/payment_lib.php';

    require_once __DIR__ . '/notify_lib.php';
    $get = $pdo->prepare("SELECT user_id, service FROM bookings WHERE id = ? AND status = 'upcoming'");
    $get->execute([$id]);
    $row = $get->fetch();
    if (!$row) return false;
    $userId = $row['user_id'];

    $pdo->prepare(
        "UPDATE bookings SET status = 'completed',
           payment_status = IF(payment_method = 'Cash', 'paid', payment_status)
         WHERE id = ?")->execute([$id]);

    notify($pdo, (int)$userId, 'booking', 'Service completed',
           $row['service'] . ' (' . booking_code($id) . ') is completed. Open Bookings to rate it.', 'done:' . $id);
    referral_reward_for_user($pdo, (int)$userId);
    reward_online_payment($pdo, $id);
    return true;
}
