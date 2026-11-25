package com.sau.backend.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** dept tablosunun bir satırı. */
@Getter
@Setter
@NoArgsConstructor
public class Dept {

    private Integer deptno;
    private String dname;
    private String loc;
}
