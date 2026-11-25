package com.sau;

import java.util.Map;

public enum Topic {
    ACCOUNTING(10),
    RESEARCH(20),
    SALES(30),
    OPERATIONS(40);

    /** empno -> deptno, emp.csv'den (POS kişinin gerçek departman topic'ine yazsın diye). */
    private static final Map<Integer, Integer> EMP_DEPT = Map.ofEntries(
            Map.entry(7369, 20), Map.entry(7499, 30), Map.entry(7521, 30), Map.entry(7566, 20),
            Map.entry(7654, 30), Map.entry(7698, 30), Map.entry(7782, 10), Map.entry(7788, 20),
            Map.entry(7839, 10), Map.entry(7844, 30), Map.entry(7876, 20), Map.entry(7900, 30),
            Map.entry(7902, 20), Map.entry(7934, 10));

    private final int value;

    Topic(int value) {
        this.value = value;
    }

    public static String getTopic(int val) {
        for (Topic t : Topic.values()) {
            if (t.value == val) return t.name();
        }
        return null;
    }

    /** Çalışanın kendi departmanının topic adı. Bilinmeyen empno için IllegalArgumentException. */
    public static String forEmpno(int empno) {
        Integer deptno = EMP_DEPT.get(empno);
        if (deptno == null) {
            throw new IllegalArgumentException("Unknown empno: " + empno);
        }
        return getTopic(deptno);
    }
}
