<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head>
    <meta charset="UTF-8"/>
    <title>Реєстр замовлень</title>
    <style><#include "_style.ftlh"></style>
</head>
<body>

<table class="header-table">
    <tr>
        <td>
            <div class="doc-title">Адміністративний звіт: реєстр замовлень</div>
            <div class="muted">Сформовано: ${report.generatedAt} (${report.zoneId})</div>
        </td>
        <td class="num">
            <strong>Усього записів: ${report.totalCount?c}</strong><br/>
            <span class="muted">Загальна сума: ${report.totalRevenueFormatted} грн</span>
        </td>
    </tr>
</table>

<table class="items">
    <thead>
    <tr>
        <th style="width: 16%;">Номер</th>
        <th style="width: 28%;">Клієнт</th>
        <th style="width: 22%;">Дата (${report.zoneId})</th>
        <th style="width: 16%;">Статус</th>
        <th class="num" style="width: 18%;">Сума, грн</th>
    </tr>
    </thead>
    <tbody>
    <#list report.rows as row>
        <tr class="${row?item_parity}">
            <td>${row.orderNumber}</td>
            <td>${row.customerName}</td>
            <td>${row.createdAtFormatted}</td>
            <td>${row.statusLabel}</td>
            <td class="num">${row.totalFormatted}</td>
        </tr>
    </#list>
    </tbody>
</table>

</body>
</html>