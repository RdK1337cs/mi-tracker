<?php
// Visor web de los datos recibidos. Accede con:  view.php?token=TU_SECRETO

$TOKEN = 'CAMBIAME';
if (($_GET['token'] ?? '') !== $TOKEN) {
    http_response_code(403);
    exit('Token invalido');
}
$db = new PDO('sqlite:' . __DIR__ . '/datos.db');
$filtro = $_GET['f'] ?? '';

$q = 'SELECT fecha, app, contenido FROM teclado';
$params = [];
if ($filtro !== '') {
    $q .= ' WHERE app LIKE ? OR contenido LIKE ?';
    $params = ["%$filtro%", "%$filtro%"];
}
$q .= ' ORDER BY id DESC LIMIT 300';
$st = $db->prepare($q);
$st->execute($params);
$teclado = $st->fetchAll(PDO::FETCH_ASSOC);

$gps = $db->query('SELECT fecha, lat, lon, acc FROM gps ORDER BY id DESC LIMIT 300')->fetchAll(PDO::FETCH_ASSOC);
?>
<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Mi Tracker - Registros</title>
<style>
body{font-family:system-ui,sans-serif;max-width:900px;margin:20px auto;padding:0 12px}
h1{font-size:1.2rem}
input{width:100%;padding:8px;margin-bottom:16px}
table{width:100%;border-collapse:collapse;font-size:.85rem}
th,td{border:1px solid #ddd;padding:6px;text-align:left;vertical-align:top}
th{background:#f2f2f2}
.cont{white-space:pre-wrap;word-break:break-word}
a{color:#1B5E20}
</style>
</head>
<body>
<h1>Registros de Mi Tracker</h1>
<form method="get">
<input type="hidden" name="token" value="<?= htmlspecialchars($_GET['token'] ?? '') ?>">
<input type="text" name="f" value="<?= htmlspecialchars($filtro) ?>" placeholder="Filtrar teclado por app o texto...">
</form>

<h2>Teclado (<?= count($teclado) ?>)</h2>
<table>
<tr><th>Fecha</th><th>App</th><th>Contenido</th></tr>
<?php foreach ($teclado as $t): ?>
<tr>
<td><?= htmlspecialchars($t['fecha']) ?></td>
<td><?= htmlspecialchars($t['app']) ?></td>
<td class="cont"><?= htmlspecialchars($t['contenido']) ?></td>
</tr>
<?php endforeach; ?>
</table>

<h2>GPS (<?= count($gps) ?>)</h2>
<table>
<tr><th>Fecha</th><th>Ubicación</th></tr>
<?php foreach ($gps as $g): ?>
<tr>
<td><?= htmlspecialchars($g['fecha']) ?></td>
<td>
<a href="https://maps.google.com/?q=<?= $g['lat'] ?>,<?= $g['lon'] ?>" target="_blank">
<?= $g['lat'] ?>, <?= $g['lon'] ?></a>
(precisión <?= htmlspecialchars((string)$g['acc']) ?> m)
</td>
</tr>
<?php endforeach; ?>
</table>
</body>
</html>