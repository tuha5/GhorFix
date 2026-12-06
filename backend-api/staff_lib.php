<?php
/** Helpers for owner / manager / worker accounts. Needs config.php loaded first. */

/** The fields of work. Customer-facing categories will come from the database in the prices step. */
function staff_categories(): array {
    return ['Home Cleaning', 'Laundry', 'Health at Home', 'Handyman', 'AC Service', 'Pest & Gardening'];
}

/** Staff tokens last 30 days; only the SHA-256 hash is stored */
function staff_new_token(int $staffId): string {
    $token = bin2hex(random_bytes(32));
    $stmt = db()->prepare(
        'INSERT INTO staff_tokens (staff_id, token_hash, expires_at)
         VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 30 DAY))');
    $stmt->execute([$staffId, hash('sha256', $token)]);
    return $token;
}

function staff_json(array $s): array {
    return [
        'id'       => (int)$s['id'],
        'name'     => $s['name'],
        'phone'    => $s['phone'],
        'role'     => $s['role'],
        'category' => $s['category'] ?? '',
    ];
}

/**
 * Checks the token and returns the staff row.
 * 401 = token missing/expired (the app logs out). 403 = logged in, but this role may not do that.
 * Usage: $me = staff_auth($in);                    // any approved staff
 *        $me = staff_auth($in, ['owner']);         // owner only
 *        $me = staff_auth($in, ['owner','manager']);
 */
function staff_auth(array $in, array $roles = []): array {
    $token = $in['token'] ?? '';
    if (!is_string($token) || strlen($token) !== 64) fail('Please log in again', 401);

    $stmt = db()->prepare(
        "SELECT s.* FROM staff_tokens t JOIN staff s ON s.id = t.staff_id
         WHERE t.token_hash = ? AND t.expires_at > NOW() AND s.active = 1 AND (s.approval = 'approved' OR s.role = 'owner')");
    $stmt->execute([hash('sha256', $token)]);
    $staff = $stmt->fetch();
    if (!$staff) fail('Please log in again', 401);

    if ($roles && !in_array($staff['role'], $roles, true)) fail('You are not allowed to do this', 403);
    return $staff;
}

/** Owner always. Manager only while app_settings 'manager_can_edit_content' = 1. */
function staff_can_edit_content(array $me): bool {
    if ($me['role'] === 'owner') return true;
    if ($me['role'] !== 'manager') return false;
    require_once __DIR__ . '/payment_lib.php';
    return setting(db(), 'manager_can_edit_content', '1') === '1';
}

/** Use at the top of every endpoint that changes prices, offers, promos, banners or home cards. */
function staff_require_content_editor(array $in): array {
    $me = staff_auth($in, ['owner', 'manager']);
    if (!staff_can_edit_content($me)) fail('Only the owner can change this', 403);
    return $me;
}
