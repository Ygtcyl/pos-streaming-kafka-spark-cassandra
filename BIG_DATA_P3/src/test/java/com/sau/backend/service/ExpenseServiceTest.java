package com.sau.backend.service;

import com.datastax.oss.driver.api.core.CqlSession;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gerçek Cassandra (pos.expenses) üzerinde; POS'ta olmayan 9991/9992 numaralarını kullanır ve temizler. */
@SpringBootTest
class ExpenseServiceTest {

    static CqlSession cql;

    @Autowired ExpenseService expenseService;

    @BeforeAll static void connect() {
        cql = CqlSession.builder()
                .addContactPoint(new InetSocketAddress("127.0.0.1", 9042))
                .withLocalDatacenter("datacenter1")
                .build();
    }

    @AfterAll static void disconnect() { cql.close(); }

    @BeforeEach void insertRows() {
        String ins = "INSERT INTO pos.expenses (empno, date_time, description, type, count, payment, topic) VALUES ";
        cql.execute(ins + "(9991, '2026-01-01 10:00:00+0000', 'T1', 'Food', 1, 10.10, 'TEST')");
        cql.execute(ins + "(9991, '2026-01-01 11:00:00+0000', 'T2', 'Food', 2, 20.20, 'TEST')");
        cql.execute(ins + "(9991, '2026-01-01 12:00:00+0000', 'T3', 'Food', 3, 0.05, 'TEST')");
    }

    @AfterEach void deleteRows() { cql.execute("DELETE FROM pos.expenses WHERE empno IN (9991, 9992)"); }

    @Test void sumsPayments()             { assertEquals(new BigDecimal("30.35"), expenseService.totalFor(9991)); }
    @Test void noExpensesGivesZero()      { assertEquals(new BigDecimal("0.00"),  expenseService.totalFor(9992)); }
    @Test void recentIsNewestFirst() {
        var r = expenseService.recentFor(9991, 2);
        assertEquals(2, r.size());
        assertEquals(new BigDecimal("0.05"), r.get(0).payment());
        assertEquals("T3", r.get(0).description());
    }
    @Test void recentEmptyForNoExpenses() { assertTrue(expenseService.recentFor(9992, 10).isEmpty()); }
}
