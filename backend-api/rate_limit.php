<?php
/** Attempt limiter. Times are stored as unix seconds in the rate_limits table. */

function client_ip(): string {
    return substr((string)($_SERVER['REMOTE_ADDR'] ?? 'unknown'), 0, 45);
}

function rate_count(PDO $pdo, string $bucket, string $ident, int $window): int {
    $s = $pdo->prepare('SELECT COUNT(*) FROM rate_limits WHERE bucket = ? AND ident = ? AND ts > ?');
    $s->execute([$bucket, $ident, time() - $window]);
    return (int)$s->fetchColumn();
}

/** Records one attempt */
function rate_hit(PDO $pdo, string $bucket, string $ident): void {
    $pdo->prepare('INSERT INTO rate_limits (bucket, ident, ts) VALUES (?, ?, ?)')
        ->execute([$bucket, $ident, time()]);
    if (random_int(1, 100) === 1) {                       // tidy up old rows now and then
        $pdo->prepare('DELETE FROM rate_limits WHERE ts < ?')->execute([time() - 86400]);
    }
}

/** Forgets the attempts of one identity (use after a successful login) */
function rate_clear(PDO $pdo, string $bucket, string $ident): void {
    $pdo->prepare('DELETE FROM rate_limits WHERE bucket = ? AND ident = ?')->execute([$bucket, $ident]);
}

/** Stops the request with HTTP 429 when the identity used up its attempts. Never 401 (the app logs out on 401). */
function rate_guard(PDO $pdo, string $bucket, string $ident, int $max, int $window): void {
    if (rate_count($pdo, $bucket, $ident, $window) >= $max) {
        fail('Too many attempts. Please try again in a few minutes.', 429);
    }
}
