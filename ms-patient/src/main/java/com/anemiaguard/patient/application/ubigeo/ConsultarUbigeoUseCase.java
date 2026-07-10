package com.anemiaguard.patient.application.ubigeo;

import com.anemiaguard.patient.api.ubigeo.dto.DepartamentoDTO;
import com.anemiaguard.patient.api.ubigeo.dto.DistritoDTO;
import com.anemiaguard.patient.api.ubigeo.dto.ProvinciaDTO;
import com.anemiaguard.patient.infrastructure.persistence.ubigeo.UbigeoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultarUbigeoUseCase {

    private final UbigeoRepository ubigeoRepo;

    public List<DepartamentoDTO> departamentos() {
        return ubigeoRepo.findDepartamentos().stream()
                .map(r -> new DepartamentoDTO((String) r[0], (String) r[1]))
                .toList();
    }

    public List<ProvinciaDTO> provincias(String codigoDep) {
        return ubigeoRepo.findProvinciasByDep(codigoDep).stream()
                .map(r -> new ProvinciaDTO((String) r[0], (String) r[1]))
                .toList();
    }

    public List<DistritoDTO> distritos(String codigoProv) {
        return ubigeoRepo.findDistritosByProv(codigoProv).stream()
                .map(r -> new DistritoDTO((String) r[0], (String) r[1]))
                .toList();
    }
}
