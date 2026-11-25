package com.sau.backend.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** emp tablosunun bir satırı (JdbcClient ile sütun adlarından eşlenir). */
@Getter
@Setter
@NoArgsConstructor
public class Emp {

    private Integer empno;
    private String ename;
    private String job;
    /** Yöneticinin empno'su; KING için null. */
    private Integer mgr;
    private LocalDate hiredate;
    private BigDecimal sal;
    /** Komisyon; çoğu çalışan için null. */
    private BigDecimal comm;
    private Integer deptno;
    /** HDFS /images altındaki dosya adı (ör. scott.jpg). */
    private String img;
}
