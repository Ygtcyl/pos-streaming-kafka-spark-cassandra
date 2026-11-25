package com.sau.backend.repository;

import com.sau.backend.entity.Emp;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** emp tablosu (Postgres). JPA yerine JdbcClient: Spark 3.5 ile ANTLR sürüm çakışmasını önler. */
@Repository
@RequiredArgsConstructor
public class EmpRepository {

    private static final String SELECT =
            "SELECT empno, ename, job, mgr, hiredate, sal, comm, deptno, img FROM emp";

    private final JdbcClient jdbc;

    public long count() {
        return jdbc.sql("SELECT count(*) FROM emp").query(Long.class).single();
    }

    public Optional<Emp> findById(int empno) {
        return jdbc.sql(SELECT + " WHERE empno = ?").param(empno).query(Emp.class).optional();
    }

    public Optional<Emp> findFirstByEnameIgnoreCase(String ename) {
        return jdbc.sql(SELECT + " WHERE upper(ename) = upper(?) ORDER BY empno LIMIT 1")
                .param(ename).query(Emp.class).optional();
    }

    /** Tüm çalışanlar, isme göre sıralı. */
    public List<Emp> findAll() {
        return jdbc.sql(SELECT + " ORDER BY ename").query(Emp.class).list();
    }
}
