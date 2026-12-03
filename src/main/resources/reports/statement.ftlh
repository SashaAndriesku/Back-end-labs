<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head>
    <meta charset="UTF-8"/>
    <title>Акт підтвердження № ${statement.documentNumber}</title>
    <style><#include "_style.ftlh"></style>
</head>
<body>

<div class="doc-title">Акт підтвердження розрахунків № ${statement.documentNumber}</div>
<div class="muted">Зафіксовано у системі: ${statement.issuedAtFormatted} (${statement.zoneId})</div>

<div class="meta-box" style="margin-top: 14px;">
    <strong>Контрагент:</strong> ${statement.customerName}<br/>
    <strong>Замовлення-підстава:</strong> ${statement.orderNumber}<br/>
    <strong>Підтверджена сума:</strong> ${statement.totalFormatted} грн
</div>

<p>
    Цей документ зафіксовано в архіві підприємства та не підлягає повторній перегенерації
    при зміні поточних цін або налаштувань системи.
</p>

</body>
</html>