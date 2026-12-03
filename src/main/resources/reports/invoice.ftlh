<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head>
    <meta charset="UTF-8"/>
    <title>Рахунок ${invoice.invoiceNumber}</title>
    <style><#include "_style.ftlh"></style>
</head>
<body>

<table class="header-table">
    <tr>
        <td>
            <div class="doc-title">Рахунок-підтвердження № ${invoice.invoiceNumber}</div>
            <div class="muted">Дата формування: ${invoice.formattedDate} (${invoice.zoneId})</div>
        </td>
        <td class="num">
            <strong>ТОВ «ТехноСклад Україна»</strong><br/>
            <span class="muted">ЄДРПОУ 12345678 &#160;|&#160; м. Київ</span>
        </td>
    </tr>
</table>

<div class="meta-box">
    <strong>Замовник:</strong> ${invoice.customerName}<br/>
    <strong>Email:</strong> ${invoice.customerEmail}<br/>
    <strong>Статус замовлення:</strong> ${invoice.statusLabel}
</div>

<table class="items">
    <thead>
    <tr>
        <th style="width: 6%;">#</th>
        <th style="width: 46%;">Найменування товару</th>
        <th class="num" style="width: 14%;">К-сть</th>
        <th class="num" style="width: 17%;">Ціна, грн</th>
        <th class="num" style="width: 17%;">Сума, грн</th>
    </tr>
    </thead>
    <tbody>
    <#list invoice.lines as line>
        <tr class="${line?item_parity}">
            <td>${line?index + 1}</td>
            <td>${line.productName}</td>
            <td class="num">${line.quantity?c}</td>
            <td class="num">${line.unitPriceFormatted}</td>
            <td class="num">${line.lineTotalFormatted}</td>
        </tr>
    </#list>
    </tbody>
</table>

<table class="summary-table">
    <tr>
        <td>Проміжний підсумок:</td>
        <td class="num">${invoice.subtotalFormatted} грн</td>
    </tr>
    <#if invoice.hasDiscount>
        <tr>
            <td>Знижка (${invoice.discountPercent}%):</td>
            <td class="num">-${invoice.discountAmountFormatted} грн</td>
        </tr>
    </#if>
    <tr class="summary-total">
        <td>До сплати:</td>
        <td class="num">${invoice.grandTotalFormatted} грн</td>
    </tr>
</table>

<div class="footer-note">
    Документ сформовано автоматично. Валюта розрахунків — гривня (UAH).
</div>

</body>
</html>