package org.example.lab_11.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.example.lab_11.audit.AuditRevision;
import org.example.lab_11.domain.Product;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductHistoryService {

    private final EntityManager entityManager;
    private final JdbcTemplate jdbcTemplate;

    public record DbAuditLogEntry(
            Long auditId,
            Long productId,
            String operation,
            String oldSku,
            String newSku,
            BigDecimal oldPrice,
            BigDecimal newPrice,
            Integer oldStock,
            Integer newStock,
            String dbUser,
            Instant changedAt
    ) {
    }

    @Transactional(readOnly = true)
    public List<ProductRevisionDto> getProductHistory(Long productId) {
        AuditReader reader = AuditReaderFactory.get(entityManager);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = reader.createQuery()
                .forRevisionsOfEntity(Product.class, false, true)
                .add(AuditEntity.id().eq(productId))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        return rows.stream().map(row -> {
            Product snapshot = (Product) row[0];
            AuditRevision rev = (AuditRevision) row[1];
            RevisionType revType = (RevisionType) row[2];

            return new ProductRevisionDto(
                    rev.getId(),
                    revType.name(),
                    Instant.ofEpochMilli(rev.getTimestamp()),
                    rev.getChangedBy(),
                    snapshot.getId(),
                    snapshot.getSku(),
                    snapshot.getName(),
                    snapshot.getPrice()
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<DbAuditLogEntry> getDatabaseTriggerLogs() {
        return jdbcTemplate.query(
                "SELECT * FROM product_db_audit_log ORDER BY audit_id ASC",
                (rs, rowNum) -> {
                    Timestamp ts = rs.getTimestamp("changed_at");
                    return new DbAuditLogEntry(
                            rs.getLong("audit_id"),
                            rs.getLong("product_id"),
                            rs.getString("operation"),
                            rs.getString("old_sku"),
                            rs.getString("new_sku"),
                            rs.getBigDecimal("old_price"),
                            rs.getBigDecimal("new_price"),
                            (Integer) rs.getObject("old_stock"),
                            (Integer) rs.getObject("new_stock"),
                            rs.getString("db_user"),
                            ts != null ? ts.toInstant() : null
                    );
                }
        );
    }
}