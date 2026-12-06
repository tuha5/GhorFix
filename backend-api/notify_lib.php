<?php
/**
 * Adds a notification for a user. $refKey makes it safe to call twice for the same event
 * (the second call is ignored). A failure here never breaks the main action.
 */
function notify(PDO $pdo, int $userId, string $type, string $title, string $body, ?string $refKey = null): void {
    try {
        $pdo->prepare('INSERT INTO notifications (user_id, type, title, body, ref_key) VALUES (?, ?, ?, ?, ?)')
            ->execute([$userId, $type, mb_substr($title, 0, 80), mb_substr($body, 0, 255), $refKey]);
    } catch (PDOException $e) {
        if ($e->getCode() !== '23000') error_log('notify failed: ' . $e->getMessage());
    }
}
