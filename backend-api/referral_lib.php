<?php
const REFERRAL_BONUS = 50;   // taka, paid to both users

/** Returns the user's code, creating a unique one on first use */
function ensure_referral_code(PDO $pdo, int $userId): string {
    $get = $pdo->prepare('SELECT referral_code FROM users WHERE id = ?');
    $get->execute([$userId]);
    $code = $get->fetchColumn();
    if ($code) return $code;

    $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';   // no 0/O/1/I to avoid mix-ups
    for ($try = 0; $try < 10; $try++) {
        $new = '';
        for ($i = 0; $i < 8; $i++) $new .= $alphabet[random_int(0, strlen($alphabet) - 1)];
        try {
            $upd = $pdo->prepare('UPDATE users SET referral_code = ? WHERE id = ? AND referral_code IS NULL');
            $upd->execute([$new, $userId]);
        } catch (PDOException $e) {
            if ($e->getCode() === '23000') continue;   // code already taken, try another
            throw $e;
        }
        // Re-read: if two requests raced, both must return the same stored code
        $get->execute([$userId]);
        $code = $get->fetchColumn();
        if ($code) return $code;
    }
    throw new RuntimeException('Could not generate referral code');
}

/** Call this when a user's booking becomes 'completed'. Pays both sides once. */
function referral_reward_for_user(PDO $pdo, int $refereeId): void {
    $pdo->beginTransaction();
    try {
        $sel = $pdo->prepare("SELECT * FROM referrals WHERE referee_id = ? AND status = 'pending' FOR UPDATE");
        $sel->execute([$refereeId]);
        $ref = $sel->fetch();
        if (!$ref) { $pdo->commit(); return; }

        $key = 'ref:' . $ref['id'];
        $ins = $pdo->prepare(
            'INSERT INTO wallet_transactions (user_id, amount, type, note, ref_key) VALUES (?, ?, ?, ?, ?)');
        $ins->execute([(int)$ref['referrer_id'], REFERRAL_BONUS, 'referral_bonus', 'Friend joined with your code', $key]);
        $ins->execute([$refereeId, REFERRAL_BONUS, 'referral_bonus', 'Referral code bonus', $key]);

        $pdo->prepare("UPDATE referrals SET status = 'rewarded', rewarded_at = NOW() WHERE id = ?")
            ->execute([(int)$ref['id']]);
        $pdo->commit();
        require_once __DIR__ . '/notify_lib.php';
        notify($pdo, (int)$ref['referrer_id'], 'reward', 'Referral bonus',
               '৳' . REFERRAL_BONUS . ' was added to your wallet: a friend completed their first booking.', 'ref:' . $ref['id']);
        notify($pdo, $refereeId, 'reward', 'Referral bonus',
               '৳' . REFERRAL_BONUS . ' was added to your wallet for using a friend\'s code.', 'ref:' . $ref['id']);
    } catch (Throwable $e) {
        $pdo->rollBack();
        throw $e;
    }
}

function wallet_balance(PDO $pdo, int $userId): int {
    $s = $pdo->prepare('SELECT COALESCE(SUM(amount), 0) FROM wallet_transactions WHERE user_id = ?');
    $s->execute([$userId]);
    return (int)$s->fetchColumn();
}