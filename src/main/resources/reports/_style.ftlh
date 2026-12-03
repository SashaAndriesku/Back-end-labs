@page {
    size: A4;
    margin: 18mm 15mm 20mm 15mm;
    @bottom-center {
        content: "Сторінка " counter(page) " з " counter(pages);
        font-family: 'DejaVu Sans', sans-serif;
        font-size: 9pt;
        color: #555555;
    }
}

body {
    font-family: 'DejaVu Sans', sans-serif;
    font-size: 10pt;
    color: #1f2937;
    margin: 0;
    padding: 0;
}

.header-table {
    width: 100%;
    border-collapse: collapse;
    margin-bottom: 18px;
}

.header-table td {
    vertical-align: top;
}

.doc-title {
    font-size: 18pt;
    font-weight: bold;
    color: #111827;
    margin: 0 0 4px 0;
}

.muted {
    color: #6b7280;
    font-size: 9pt;
}

.meta-box {
    background-color: #f9fafb;
    border: 1px solid #e5e7eb;
    padding: 10px 12px;
    margin-bottom: 16px;
}

table.items {
    width: 100%;
    border-collapse: collapse;
    margin-top: 8px;
}

table.items thead {
    display: table-header-group;
}

table.items tr {
    page-break-inside: avoid;
}

table.items th {
    background-color: #1f2937;
    color: #ffffff;
    font-weight: bold;
    text-align: left;
    padding: 8px;
    border: 1px solid #1f2937;
    font-size: 9pt;
}

table.items td {
    padding: 7px 8px;
    border: 1px solid #d1d5db;
    font-size: 9.5pt;
}

table.items tr.even {
    background-color: #f9fafb;
}

.num {
    text-align: right;
}

.summary-table {
    width: 45%;
    margin-left: auto;
    margin-top: 14px;
    border-collapse: collapse;
}

.summary-table td {
    padding: 6px 8px;
    border-bottom: 1px solid #e5e7eb;
}

.summary-total td {
    font-weight: bold;
    font-size: 11pt;
    border-top: 2px solid #111827;
    border-bottom: 2px solid #111827;
}

.footer-note {
    margin-top: 24px;
    font-size: 8.5pt;
    color: #6b7280;
}