package com.anemiaguard.patient.api.ubigeo;

import com.anemiaguard.patient.api.ubigeo.dto.DepartamentoDTO;
import com.anemiaguard.patient.api.ubigeo.dto.DistritoDTO;
import com.anemiaguard.patient.api.ubigeo.dto.ProvinciaDTO;
import com.anemiaguard.patient.application.ubigeo.ConsultarUbigeoUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ubigeo")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class UbigeoController {

    private final ConsultarUbigeoUseCase useCase;

    @GetMapping("/departamentos")
    public List<DepartamentoDTO> departamentos() {
        return useCase.departamentos();
    }

    @GetMapping("/provincias")
    public List<ProvinciaDTO> provincias(@RequestParam String dep) {
        return useCase.provincias(dep);
    }

    @GetMapping("/distritos")
    public List<DistritoDTO> distritos(@RequestParam String prov) {
        return useCase.distritos(prov);
    }
}
