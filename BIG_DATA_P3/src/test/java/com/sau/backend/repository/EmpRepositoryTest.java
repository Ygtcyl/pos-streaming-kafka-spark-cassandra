package com.sau.backend.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
class EmpRepositoryTest {

    @Autowired EmpRepository empRepository;
    @Autowired DeptRepository deptRepository;

    @Test void loadsAll14()            { assertEquals(14, empRepository.count()); }
    @Test void kingHasNoManager()      { assertNull(empRepository.findById(7839).orElseThrow().getMgr()); }
    @Test void findsNameIgnoringCase() { assertEquals(7788, empRepository.findFirstByEnameIgnoreCase("scott").orElseThrow().getEmpno()); }
    @Test void deptOfScottIsResearch() { assertEquals("RESEARCH", deptRepository.findById(20).orElseThrow().getDname()); }
}
