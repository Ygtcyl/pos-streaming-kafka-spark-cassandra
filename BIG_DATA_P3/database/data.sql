INSERT INTO dept (deptno, dname, loc) VALUES
 (10, 'ACCOUNTING', 'NEW YORK'),
 (20, 'RESEARCH',   'DALLAS'),
 (30, 'SALES',      'CHICAGO'),
 (40, 'OPERATIONS', 'BOSTON');

INSERT INTO emp (empno, ename, job, mgr, hiredate, sal, comm, deptno, img) VALUES
 (7369, 'SMITH',  'CLERK',     7902, DATE '1980-12-17',  800, NULL, 20, 'smith.jpg'),
 (7499, 'ALLEN',  'SALESMAN',  7698, DATE '1981-02-20', 1600,  300, 30, 'allen.jpg'),
 (7521, 'WARD',   'SALESMAN',  7698, DATE '1981-02-22', 1250,  500, 30, 'ward.jpg'),
 (7566, 'JONES',  'MANAGER',   7839, DATE '1981-04-02', 2975, NULL, 20, 'jones.jpg'),
 (7654, 'MARTIN', 'SALESMAN',  7698, DATE '1981-09-28', 1250, 1400, 30, 'martin.jpg'),
 (7698, 'BLAKE',  'MANAGER',   7839, DATE '1981-05-01', 2850, NULL, 30, 'blake.jpg'),
 (7782, 'CLARK',  'MANAGER',   7839, DATE '1981-06-09', 2450, NULL, 10, 'clark.jpg'),
 (7788, 'SCOTT',  'ANALYST',   7566, DATE '1982-12-09', 3000, NULL, 20, 'scott.jpg'),
 (7839, 'KING',   'PRESIDENT', NULL, DATE '1981-11-17', 5000, NULL, 10, 'king.jpg'),
 (7844, 'TURNER', 'SALESMAN',  7698, DATE '1981-09-08', 1500,    0, 30, 'turner.jpg'),
 (7876, 'ADAMS',  'CLERK',     7788, DATE '1983-01-12', 1100, NULL, 20, 'adams.jpg'),
 (7900, 'JAMES',  'CLERK',     7698, DATE '1981-12-03',  950, NULL, 30, 'james.jpg'),
 (7902, 'FORD',   'ANALYST',   7566, DATE '1981-12-03', 3000, NULL, 20, 'ford.jpg'),
 (7934, 'MILLER', 'CLERK',     7782, DATE '1982-01-23', 1300, NULL, 10, 'miller.jpg');
