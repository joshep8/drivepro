package com.drivepro.app.controller;

import com.drivepro.app.repository.PaqueteRepository;
import com.drivepro.app.repository.TipoLicenciaRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final PaqueteRepository      paqueteRepo;
    private final TipoLicenciaRepository licenciaRepo;

    public HomeController(PaqueteRepository pr, TipoLicenciaRepository lr) {
        this.paqueteRepo  = pr;
        this.licenciaRepo = lr;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("paquetes",   paqueteRepo.findAll());
        model.addAttribute("licencias",  licenciaRepo.findAll());
        return "home";
    }
}
