package com.sau.backend.controller;

import com.sau.backend.dto.EmpView;
import com.sau.backend.dto.ExpenseRow;
import com.sau.backend.entity.Emp;
import com.sau.backend.service.EmpService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmpController.class)
class EmpControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean EmpService empService;

    private static Emp emp(int empno, String ename) {
        Emp e = new Emp();
        e.setEmpno(empno);
        e.setEname(ename);
        e.setJob("ANALYST");
        return e;
    }

    @Test void indexListsEmployees() throws Exception {
        when(empService.listAll()).thenReturn(List.of(emp(7788, "SCOTT")));
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("SCOTT")))
                .andExpect(content().string(containsString("/emp/7788")));
    }

    @Test void searchRedirects() throws Exception {
        when(empService.findEmpnoByName("scott")).thenReturn(Optional.of(7788));
        mvc.perform(get("/search").param("name", "scott"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/emp/7788"));
    }

    @Test void searchNotFound() throws Exception {
        when(empService.findEmpnoByName("xyz")).thenReturn(Optional.empty());
        when(empService.listAll()).thenReturn(List.of(emp(7788, "SCOTT")));
        mvc.perform(get("/search").param("name", "xyz"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("bulunamad")))
                .andExpect(content().string(containsString("xyz")));
    }

    @Test void kingPageRenders() throws Exception {   // İnceleme Odağı 1 ve 2
        when(empService.view(7839)).thenReturn(Optional.of(new EmpView(
                7839, "KING", "PRESIDENT", null, new BigDecimal("5000.00"), null,
                "ACCOUNTING", "king.jpg", new BigDecimal("0.00"), List.of())));
        mvc.perform(get("/emp/7839"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("KING")))
                .andExpect(content().string(containsString("ACCOUNTING")))
                .andExpect(content().string(containsString("–")))
                .andExpect(content().string(containsString("class=\"total\">0.00<")))
                .andExpect(content().string(containsString("Henüz harcama yok")))
                .andExpect(content().string(containsString("/images/king.jpg")));
    }

    @Test void scottPageShowsRecentExpenses() throws Exception {
        when(empService.view(7788)).thenReturn(Optional.of(new EmpView(
                7788, "SCOTT", "ANALYST", "JONES", new BigDecimal("3000.00"), null, "RESEARCH", "scott.jpg",
                new BigDecimal("310.90"),
                List.of(new ExpenseRow(LocalDateTime.of(2026, 11, 25, 14, 0, 5), "Tea", "Food", 2, new BigDecimal("310.90"))))));
        mvc.perform(get("/emp/7788"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("JONES")))
                .andExpect(content().string(containsString("class=\"total\">310.90<")))
                .andExpect(content().string(containsString("25.11.2026 14:00:05")))
                .andExpect(content().string(containsString("Tea")))
                .andExpect(content().string(containsString("Food")));
    }

    @Test void unknownEmpIs404() throws Exception {
        when(empService.view(1)).thenReturn(Optional.empty());
        mvc.perform(get("/emp/1")).andExpect(status().isNotFound());
    }
}
