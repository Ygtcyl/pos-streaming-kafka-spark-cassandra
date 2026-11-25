package com.sau;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TopicTest {
    @Test void scottIsResearch()    { assertEquals("RESEARCH",   Topic.forEmpno(7788)); }
    @Test void kingIsAccounting()   { assertEquals("ACCOUNTING", Topic.forEmpno(7839)); }
    @Test void allenIsSales()       { assertEquals("SALES",      Topic.forEmpno(7499)); }
    @Test void unknownEmpnoThrows() { assertThrows(IllegalArgumentException.class, () -> Topic.forEmpno(1234)); }
}
