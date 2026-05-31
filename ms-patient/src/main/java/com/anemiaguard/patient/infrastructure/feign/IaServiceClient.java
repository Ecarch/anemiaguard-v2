package com.anemiaguard.patient.infrastructure.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ia-service", url = "${ia.service.url}")
interface IaServiceClient {

    @PostMapping("/ia/imagen/validar")
    IaImagenResponseExterno validarImagen(@RequestBody IaImagenRequestExterno request);
}
