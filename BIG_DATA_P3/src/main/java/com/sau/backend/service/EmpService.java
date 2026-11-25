package com.sau.backend.service;

import com.sau.backend.dto.EmpView;
import com.sau.backend.entity.Dept;
import com.sau.backend.entity.Emp;
import com.sau.backend.repository.DeptRepository;
import com.sau.backend.repository.EmpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/** Postgres'teki kişi/departman bilgisini Spark'ın hesapladığı harcamalarla birleştirir. */
@Service
@RequiredArgsConstructor
public class EmpService {

    static final int RECENT_LIMIT = 10;

    private final EmpRepository empRepository;
    private final DeptRepository deptRepository;
    private final ExpenseService expenseService;

    public List<Emp> listAll() {
        return empRepository.findAll();
    }

    /** Baştaki/sondaki boşluklar atılır, büyük/küçük harf önemsiz; boş girdi için boş sonuç. */
    public Optional<Integer> findEmpnoByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return empRepository.findFirstByEnameIgnoreCase(name.trim()).map(Emp::getEmpno);
    }

    public Optional<EmpView> view(int empno) {
        return empRepository.findById(empno).map(e -> new EmpView(
                e.getEmpno(),
                e.getEname(),
                e.getJob(),
                e.getMgr() == null ? null : empRepository.findById(e.getMgr()).map(Emp::getEname).orElse(null),
                e.getSal(),
                e.getComm(),
                e.getDeptno() == null ? null : deptRepository.findById(e.getDeptno()).map(Dept::getDname).orElse(null),
                e.getImg(),
                expenseService.totalFor(empno),
                expenseService.recentFor(empno, RECENT_LIMIT)));
    }
}
