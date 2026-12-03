package org.example.lab_11.audit;

import org.h2.api.Trigger;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

public class ProductDatabaseAuditTrigger implements Trigger {

    @Override
    public void init(Connection conn, String schemaName, String triggerName,
                     String tableName, boolean before, int type) {
    }

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        String operation;
        if (oldRow == null && newRow != null) {
            operation = "INSERT";
        } else if (oldRow != null && newRow != null) {
            operation = "UPDATE";
        } else if (oldRow != null) {
            operation = "DELETE";
        } else {
            operation = "UNKNOWN";
        }

        Long productId = newRow != null ? ((Number) newRow[0]).longValue() : ((Number) oldRow[0]).longValue();
        String oldSku = oldRow != null ? (String) oldRow[1] : null;
        String newSku = newRow != null ? (String) newRow[1] : null;
        BigDecimal oldPrice = oldRow != null ? (BigDecimal) oldRow[3] : null;
        BigDecimal newPrice = newRow != null ? (BigDecimal) newRow[3] : null;
        Integer oldStock = oldRow != null ? ((Number) oldRow[4]).intValue() : null;
        Integer newStock = newRow != null ? ((Number) newRow[4]).intValue() : null;

        String sql = """
                INSERT INTO product_db_audit_log
                (product_id, operation, old_sku, new_sku, old_price, new_price, old_stock, new_stock, db_user, changed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, USER(), ?)
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            ps.setString(2, operation);
            ps.setString(3, oldSku);
            ps.setString(4, newSku);
            ps.setBigDecimal(5, oldPrice);
            ps.setBigDecimal(6, newPrice);
            ps.setObject(7, oldStock);
            ps.setObject(8, newStock);
            ps.setTimestamp(9, Timestamp.from(Instant.now()));
            ps.executeUpdate();
        }
    }

    @Override
    public void close() {
    }

    @Override
    public void remove() {
    }
}