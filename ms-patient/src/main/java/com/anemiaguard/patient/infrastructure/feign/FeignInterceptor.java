package com.anemiaguard.patient.infrastructure.feign;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeignInterceptor implements RequestInterceptor {

    @Value("${ia.internal-key}")
    private String internalKey;

    @Override
    public void apply(RequestTemplate template) {
        template.header("X-Internal-Key", internalKey);
        String requestId = MDC.get("request_id");
        if (requestId != null) {
            template.header("X-Request-Id", requestId);
        }
    }
}
