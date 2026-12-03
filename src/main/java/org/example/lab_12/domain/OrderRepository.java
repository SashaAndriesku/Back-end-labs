package org.example.lab_12.domain;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class OrderRepository {

    private final Map<Long, Order> storage = new ConcurrentHashMap<>();

    public OrderRepository() {
        seedInitialData();
    }

    private void seedInitialData() {
        Instant base = Instant.parse("2026-12-01T09:15:00Z");

        save(new Order(
                1L,
                "ORD-2026-0001",
                "Коваленко Олександр Петрович",
                "kovalenko@example.ua",
                base,
                "PAID",
                new BigDecimal("10"),
                List.of(
                        new OrderItem("Ноутбук Lenovo ThinkPad T14 Gen 5", 1, new BigDecimal("48500.00")),
                        new OrderItem("Док-станція USB-C Dock Gen 2", 1, new BigDecimal("7200.00")),
                        new OrderItem("Миша бездротова Logitech MX Master 3S", 2, new BigDecimal("4150.00"))
                )
        ));

        save(new Order(
                2L,
                "ORD-2026-0002",
                "Бондаренко Ірина Сергіївна & ФОП",
                "bondarenko@example.ua",
                base.plus(3, ChronoUnit.HOURS),
                "CONFIRMED",
                BigDecimal.ZERO,
                List.of(
                        new OrderItem("Монітор Dell UltraSharp 27\" 4K <IPS>", 2, new BigDecimal("21900.00")),
                        new OrderItem("Кабель DisplayPort 2.1 (2м)", 2, new BigDecimal("650.00"))
                )
        ));

        for (long i = 3; i <= 120; i++) {
            save(new Order(
                    i,
                    String.format("ORD-2026-%04d", i),
                    "Клієнт Тестовий №" + i,
                    "client" + i + "@example.ua",
                    base.plus(i * 15, ChronoUnit.MINUTES),
                    i % 3 == 0 ? "PENDING" : "PAID",
                    i % 5 == 0 ? new BigDecimal("5") : BigDecimal.ZERO,
                    List.of(
                            new OrderItem("Клавіатура механічна Keychron K8 Pro", 1, new BigDecimal("4300.00")),
                            new OrderItem("Килимок для робочого столу XL", 1, new BigDecimal("850.00"))
                    )
            ));
        }
    }

    public void save(Order order) {
        storage.put(order.id(), order);
    }

    public Optional<Order> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    public List<Order> findAllSorted() {
        return storage.values().stream()
                .sorted((a, b) -> Long.compare(a.id(), b.id()))
                .toList();
    }

    public List<Order> findPage(int page, int size) {
        List<Order> all = findAllSorted();
        int from = page * size;
        if (from >= all.size()) {
            return List.of();
        }
        int to = Math.min(from + size, all.size());
        return new ArrayList<>(all.subList(from, to));
    }

    public int count() {
        return storage.size();
    }
}