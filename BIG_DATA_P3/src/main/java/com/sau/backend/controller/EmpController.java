package com.sau.backend.controller;

import com.sau.backend.service.EmpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class EmpController {

    private final EmpService empService;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("emps", empService.listAll());
        return "index";
    }

    /** İsimle arama: bulunursa çalışan sayfasına, bulunamazsa mesajla listeye. */
    @GetMapping("/search")
    public String search(@RequestParam(name = "name", defaultValue = "") String name, Model model) {
        return empService.findEmpnoByName(name)
                .map(empno -> "redirect:/emp/" + empno)
                .orElseGet(() -> {
                    model.addAttribute("emps", empService.listAll());
                    model.addAttribute("notFound", name);
                    return "index";
                });
    }

    @GetMapping("/emp/{empno}")
    public String emp(@PathVariable("empno") int empno, Model model) {
        model.addAttribute("emp", empService.view(empno)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Çalışan yok: " + empno)));
        return "emp";
    }
}
