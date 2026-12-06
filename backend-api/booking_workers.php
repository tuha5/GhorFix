<?php
// Workers who can take this booking, best choice first: free before busy, fewer jobs that day, better rating.
require __DIR__ . '/config.php';
require __DIR__ . '/staff_lib.php';
require __DIR__ . '/booking_lib.php';
$in = input();
$me = staff_auth($in, ['owner', 'manager']);
$pdo = db();

$st = $pdo->prepare('SELECT * FROM bookings WHERE id = ?');
$st->execute([(int)($in['booking_id'] ?? 0)]);
$b = $st->fetch();
if (!$b || !booking_visible_to($me, $b)) fail('Booking not found', 404);
if ($b['status'] !== 'upcoming') fail('Only upcoming bookings can be assigned');

$cat = booking_category((string)$b['service']);
$ts  = (int)$b['scheduled_ts'];
$day = new DateTime('@' . $ts);
$day->setTimezone(new DateTimeZone('Asia/Dhaka'));
$day->setTime(0, 0);
$ds = $day->getTimestamp();

$sql = "SELECT s.id, s.name, s.phone,
  (SELECT COUNT(*) FROM bookings x WHERE x.worker_id = s.id AND x.status = 'upcoming' AND x.id <> :b1
       AND x.scheduled_ts BETWEEN :lo AND :hi) AS conflicts,
  (SELECT COUNT(*) FROM bookings x WHERE x.worker_id = s.id AND x.status = 'upcoming' AND x.id <> :b2
       AND x.scheduled_ts >= :ds AND x.scheduled_ts < :de) AS day_jobs,
  (SELECT AVG(NULLIF(x.rating, 0)) FROM bookings x WHERE x.worker_id = s.id AND x.rating > 0) AS avg_rating,
  (SELECT COUNT(*) FROM bookings x WHERE x.worker_id = s.id AND x.status = 'completed') AS done
  FROM staff s
  WHERE s.role = 'worker' AND s.approval = 'approved' AND s.active = 1";
$p = [
    ':b1' => (int)$b['id'], ':b2' => (int)$b['id'],
    ':lo' => $ts - JOB_WINDOW_SECONDS + 1, ':hi' => $ts + JOB_WINDOW_SECONDS - 1,
    ':ds' => $ds, ':de' => $ds + 86400,
];
if ($cat !== '') { $sql .= ' AND s.category = :cat'; $p[':cat'] = $cat; }

$q = $pdo->prepare($sql);
$q->execute($p);

$items = [];
foreach ($q->fetchAll() as $w) {
    $items[] = [
        'id'      => (int)$w['id'],
        'name'    => $w['name'],
        'phone'   => $w['phone'],
        'free'    => (int)$w['conflicts'] === 0,
        'day_jobs'=> (int)$w['day_jobs'],
        'rating'  => $w['avg_rating'] === null ? 0 : round((float)$w['avg_rating'], 1),
        'done'    => (int)$w['done'],
        'current' => $b['worker_id'] !== null && (int)$b['worker_id'] === (int)$w['id'],
    ];
}
usort($items, function ($a, $c) {
    if ($a['free'] !== $c['free']) return $a['free'] ? -1 : 1;
    if ($a['day_jobs'] !== $c['day_jobs']) return $a['day_jobs'] <=> $c['day_jobs'];
    if ($a['rating'] != $c['rating']) return $c['rating'] <=> $a['rating'];
    return strcmp($a['name'], $c['name']);
});

respond(['ok' => true, 'category' => $cat, 'items' => $items]);
