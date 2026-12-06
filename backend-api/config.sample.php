<?php
// Copy this to config.php, fill in real values, and never commit config.php itself.

const DB_HOST = '127.0.0.1';
const DB_NAME = 'CHANGE_ME';
const DB_USER = 'CHANGE_ME';
const DB_PASS = 'CHANGE_ME';

// Long random secret, used by the MymyManager admin-key-gated endpoints.
const ADMIN_KEY = 'CHANGE_ME_LONG_RANDOM_STRING';

// Absolute path OUTSIDE the public web folder, e.g. one level above public_html.
const FCM_KEY_FILE = '/home/youruser/secure/mymy-firebase-key.json';

function db(): PDO {
    static $pdo = null;
    if ($pdo === null) {
        $pdo = new PDO('mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4',
            DB_USER, DB_PASS, [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC]);
    }
    return $pdo;
}

function input(): array {
    $raw = file_get_contents('php://input');
    $data = json_decode($raw, true);
    return is_array($data) ? $data : [];
}

function respond(array $data): void {
    header('Content-Type: application/json');
    echo json_encode($data);
    exit;
}

function fail(string $msg, int $code = 400): void {
    http_response_code($code);
    respond(['ok' => false, 'error' => $msg]);
}

// ... keep the rest of your real helpers (auth_user, new_token, normalize_phone, user_json,
// booking_json) exactly as they are in your actual config.php — only the secrets above change.
