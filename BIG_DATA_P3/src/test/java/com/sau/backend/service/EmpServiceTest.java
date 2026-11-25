package com.sau.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Gerçek Postgres (emp/dept); Spark/Cassandra tarafı (ExpenseService) taklit edilir. */
@SpringBootTest
class EmpServiceTest {

    @Autowired EmpService empService;
    @MockitoBean ExpenseService expenseService;

    @BeforeEach void stubExpenses() {
        when(expenseService.totalFor(anyInt())).thenReturn(new BigDecimal("123.45"));
        when(expenseService.recentFor(anyInt(), eq(10))).thenReturn(List.of());
    }

    @Test void scottView() {
        var v = empService.view(7788).orElseThrow();
        assertEquals("SCOTT", v.ename());
        assertEquals("JONES", v.managerName());
        assertEquals("RESEARCH", v.dname());
        assertNull(v.comm());
        assertEquals(new BigDecimal("123.45"), v.totalExpense());
        assertEquals("scott.jpg", v.img());
    }
    @Test void kingHasNoManagerName()      { assertNull(empService.view(7839).orElseThrow().managerName()); }
    @Test void searchTrimsAndIgnoresCase() { assertEquals(Optional.of(7788), empService.findEmpnoByName("  scott ")); }
    @Test void searchUnknownIsEmpty()      { assertTrue(empService.findEmpnoByName("nobody").isEmpty()); }
    @Test void searchBlankIsEmpty()        { assertTrue(empService.findEmpnoByName("   ").isEmpty()); }
    @Test void unknownEmpnoIsEmpty()       { assertTrue(empService.view(1).isEmpty()); }
    @Test void listsAll14()                { assertEquals(14, empService.listAll().size()); }
}
