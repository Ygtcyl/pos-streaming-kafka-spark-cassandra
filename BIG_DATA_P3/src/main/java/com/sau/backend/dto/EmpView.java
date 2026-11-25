package com.sau.backend.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Çalışan sayfasının verisi. managerName (KING) ve comm (komisyonu olmayanlar) null olabilir.
 * Departman Postgres'ten gelir; Kafka topic'inden asla alınmaz.
 */
public record EmpView(int empno, String ename, String job, String managerName,
                      BigDecimal sal, BigDecimal comm, String dname, String img,
                      BigDecimal totalExpense, List<ExpenseRow> recent) {
}
