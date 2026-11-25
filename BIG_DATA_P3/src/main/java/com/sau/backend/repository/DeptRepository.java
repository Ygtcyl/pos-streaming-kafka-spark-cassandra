package com.sau.backend.repository;

import com.sau.backend.entity.Dept;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** dept tablosu (Postgres). */
@Repository
@RequiredArgsConstructor
public class DeptRepository {

    private final JdbcClient jdbc;

    public Optional<Dept> findById(int deptno) {
        return jdbc.sql("SELECT deptno, dname, loc FROM dept WHERE deptno = ?")
                .param(deptno).query(Dept.class).optional();
    }
}
