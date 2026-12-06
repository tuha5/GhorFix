<?php
/**
 * Push notifications through Firebase Cloud Messaging (HTTP v1). Needs config.php loaded first.
 *
 * Every notification is ALWAYS saved in staff_notifications (the in-app list).
 * The push is a bonus: if Firebase is not set up yet or fails, nothing else breaks.
 *
 * Later steps call this:
 *   notify_staff($pdo, $workerId,  'New job assigned', '#BK1042 · Home Cleaning · Fri 3:00 PM', 'job_assigned', $bookingId);
 *   notify_staff($pdo, $managerId, 'Job completed',    'Rahim finished #BK1042',                'job_completed', $bookingId);
 */

// ---- Fill these two in (README, part C) ----
const FCM_PROJECT_ID = '##########';
const FCM_KEY_FILE   = '############/API/mymy-firebase-key.json';   // keep this OUTSIDE public_html

function fcm_b64url(string $s): string {
    return rtrim(strtr(base64_encode($s), '+/', '-_'), '=');
}

function fcm_http(string $url, string $body, array $headers): array {
    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_POST           => true,
        CURLOPT_POSTFIELDS     => $body,
        CURLOPT_HTTPHEADER     => $headers,
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 5,
        CURLOPT_TIMEOUT        => 8,
    ]);
    $resp = curl_exec($ch);
    $status = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);
    return ['status' => $status, 'body' => is_string($resp) ? $resp : ''];
}

/** Google access token from the service-account key file. Null if anything is missing. */
function fcm_access_token(): ?string {
    if (!is_readable(FCM_KEY_FILE)) { error_log('FCM: key file not found'); return null; }
    $key = json_decode((string)file_get_contents(FCM_KEY_FILE), true);
    if (!is_array($key) || empty($key['client_email']) || empty($key['private_key'])) {
        error_log('FCM: key file is not valid');
        return null;
    }

    $now = time();
    $header = fcm_b64url(json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
    $claims = fcm_b64url(json_encode([
        'iss'   => $key['client_email'],
        'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
        'aud'   => 'https://oauth2.googleapis.com/token',
        'iat'   => $now,
        'exp'   => $now + 3600,
    ]));

    $signature = '';
    if (!openssl_sign($header . '.' . $claims, $signature, $key['private_key'], OPENSSL_ALGO_SHA256)) return null;

    $res = fcm_http('https://oauth2.googleapis.com/token',
        http_build_query([
            'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
            'assertion'  => $header . '.' . $claims . '.' . fcm_b64url($signature),
        ]),
        ['Content-Type: application/x-www-form-urlencoded']);

    $json = json_decode($res['body'], true);
    return ($res['status'] === 200 && !empty($json['access_token'])) ? $json['access_token'] : null;
}

/** Sends one data message to one phone. Returns the HTTP status (200 = sent, 404 = token is dead). */
function fcm_send(string $accessToken, string $deviceToken, array $data): int {
    $payload = ['message' => [
        'token'   => $deviceToken,
        'data'    => array_map('strval', $data),     // data-only: the app builds the notification itself
        'android' => ['priority' => 'HIGH'],
    ]];
    $res = fcm_http(
        'https://fcm.googleapis.com/v1/projects/' . FCM_PROJECT_ID . '/messages:send',
        json_encode($payload, JSON_UNESCAPED_UNICODE),
        ['Authorization: Bearer ' . $accessToken, 'Content-Type: application/json']);
    if ($res['status'] !== 200) error_log('FCM send ' . $res['status'] . ': ' . substr($res['body'], 0, 200));
    return $res['status'];
}

/** Saves the notification for the in-app list, then tries to push it to the person's phones. */
function notify_staff(PDO $pdo, int $staffId, string $title, string $body, string $type = 'general', int $refId = 0): void {
    $title = mb_substr($title, 0, 100);
    $body  = mb_substr($body, 0, 255);

    $pdo->prepare('INSERT INTO staff_notifications (staff_id, title, body, type, ref_id) VALUES (?, ?, ?, ?, ?)')
        ->execute([$staffId, $title, $body, $type, $refId > 0 ? $refId : null]);
    $notifId = (int)$pdo->lastInsertId();

    try {
        $st = $pdo->prepare('SELECT fcm_token FROM staff_devices WHERE staff_id = ?');
        $st->execute([$staffId]);
        $tokens = $st->fetchAll(PDO::FETCH_COLUMN);
        if (!$tokens) return;

        $access = fcm_access_token();
        if ($access === null) return;

        foreach ($tokens as $t) {
            $status = fcm_send($access, $t, [
                'title' => $title, 'body' => $body, 'type' => $type, 'ref_id' => $refId, 'notif_id' => $notifId,
            ]);
            if ($status === 404) {   // phone uninstalled the app or the token expired
                $pdo->prepare('DELETE FROM staff_devices WHERE fcm_token = ?')->execute([$t]);
            }
        }
    } catch (Throwable $e) {
        error_log('FCM: ' . $e->getMessage());   // a failed push must never break the real action
    }
}
