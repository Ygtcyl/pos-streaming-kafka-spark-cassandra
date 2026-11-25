package com.sau.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Bir POS harcaması (Cassandra pos.expenses satırı, sayfada gösterim için). */
public record ExpenseRow(LocalDateTime dateTime, String description, String type, int count, BigDecimal payment) {
}
