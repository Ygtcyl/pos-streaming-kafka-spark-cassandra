-- Proje 3: emp / dept (Oracle SCOTT şeması, ödev PDF'indeki emp.csv / dept.csv)
DROP TABLE IF EXISTS emp;
DROP TABLE IF EXISTS dept;

CREATE TABLE dept (
    deptno integer PRIMARY KEY,
    dname  varchar(14) NOT NULL,
    loc    varchar(13)
);

CREATE TABLE emp (
    empno    integer PRIMARY KEY,
    ename    varchar(10) NOT NULL,
    job      varchar(9),
    mgr      integer,                       -- KING için NULL (csv'de \000)
    hiredate date,
    sal      numeric(7,2),
    comm     numeric(7,2),                  -- boş komisyon NULL
    deptno   integer REFERENCES dept(deptno),
    img      varchar(64)                    -- HDFS /images altındaki dosya adı
);
