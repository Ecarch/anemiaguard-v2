package com.anemiaguard.patient.infrastructure.feign;

import com.anemiaguard.patient.domain.ia.ImagenValidacionResult;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import feign.Feign;
import feign.Logger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.http.HttpMessageConverters;
import org.springframework.cloud.openfeign.support.SpringDecoder;
import org.springframework.cloud.openfeign.support.SpringEncoder;
import org.springframework.cloud.openfeign.support.SpringMvcContract;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * WireMock integration test: verifies that IaServiceAdapter actually fires
 * HTTP POST to /ia/imagen/validar and correctly translates the JSON response
 * into the domain type ImagenValidacionResult.
 *
 * No Spring context is started — Feign is built programmatically using
 * Spring Cloud OpenFeign's SpringMvcContract + SpringEncoder/SpringDecoder
 * (all available on the test classpath via spring-cloud-starter-openfeign).
 */
class IaServiceAdapterWireMockTest {

    static WireMockServer wireMock;
    IaServiceAdapter adapter;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
        configureFor("localhost", wireMock.port());
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @BeforeEach
    void setUp() {
        wireMock.resetAll(); // clear stubs and recorded requests between tests

        // Build a real Feign client using Spring Cloud OpenFeign's MVC contract
        // and Jackson message converters — no Spring application context needed.
        org.springframework.beans.factory.ObjectFactory<HttpMessageConverters> messageConverters =
                () -> new HttpMessageConverters(new MappingJackson2HttpMessageConverter());

        IaServiceClient feignClient = Feign.builder()
                .contract(new SpringMvcContract())
                .encoder(new SpringEncoder(messageConverters))
                .decoder(new SpringDecoder(messageConverters))
                .logLevel(Logger.Level.NONE)
                .target(IaServiceClient.class, wireMock.baseUrl());

        adapter = new IaServiceAdapter(feignClient);
    }

    // -------------------------------------------------------------------------
    // Happy-path: IA returns valid image
    // -------------------------------------------------------------------------

    @Test
    void validarImagen_iaRetornaValido_traduceADominio() {
        stubFor(post(urlEqualTo("/ia/imagen/validar"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"valid\":true,\"score\":0.91,\"failed_reasons\":[]}")));

        ImagenValidacionResult result = adapter.validarImagen(
                UUID.randomUUID(), "/storage/test.jpg");

        assertThat(result.valid()).isTrue();
        assertThat(result.score()).isEqualTo(0.91);
        assertThat(result.pendiente()).isFalse();
        assertThat(result.failedReasons()).isEmpty();

        verify(postRequestedFor(urlEqualTo("/ia/imagen/validar")));
    }

    // -------------------------------------------------------------------------
    // Image rejected with failure reasons
    // -------------------------------------------------------------------------

    @Test
    void validarImagen_iaRetornaInvalido_traduceRazonesDeRechazo() {
        stubFor(post(urlEqualTo("/ia/imagen/validar"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"valid\":false,\"score\":0.23,"
                                + "\"failed_reasons\":[\"blur\",\"dark\"]}")));

        ImagenValidacionResult result = adapter.validarImagen(
                UUID.randomUUID(), "/storage/bad.jpg");

        assertThat(result.valid()).isFalse();
        assertThat(result.score()).isEqualTo(0.23);
        assertThat(result.failedReasons()).containsExactly("blur", "dark");
        assertThat(result.pendiente()).isFalse();
    }

    // -------------------------------------------------------------------------
    // null failed_reasons in response — adapter must normalise to empty list
    // -------------------------------------------------------------------------

    @Test
    void validarImagen_iaRetornaFailedReasonsNull_adaptadorNormalizaAListaVacia() {
        stubFor(post(urlEqualTo("/ia/imagen/validar"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"valid\":true,\"score\":0.88,\"failed_reasons\":null}")));

        ImagenValidacionResult result = adapter.validarImagen(
                UUID.randomUUID(), "/storage/img.jpg");

        assertThat(result.failedReasons()).isNotNull().isEmpty();
        assertThat(result.valid()).isTrue();
    }

    // -------------------------------------------------------------------------
    // Request shape: adapter must POST with correct JSON field names
    // -------------------------------------------------------------------------

    @Test
    void validarImagen_enviaJsonConVisitIdYStoragePath() {
        UUID visitId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        stubFor(post(urlEqualTo("/ia/imagen/validar"))
                .withRequestBody(matchingJsonPath("$.visit_id",
                        equalTo("11111111-1111-1111-1111-111111111111")))
                .withRequestBody(matchingJsonPath("$.storage_path",
                        equalTo("/storage/eye.jpg")))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"valid\":true,\"score\":0.99,\"failed_reasons\":[]}")));

        ImagenValidacionResult result = adapter.validarImagen(visitId, "/storage/eye.jpg");

        assertThat(result.valid()).isTrue();
        verify(1, postRequestedFor(urlEqualTo("/ia/imagen/validar")));
    }

    // -------------------------------------------------------------------------
    // Fallback path (circuit breaker not active without Spring AOP)
    // -------------------------------------------------------------------------

    @Test
    void fallbackValidar_retornaPendiente() {
        ImagenValidacionResult result = adapter.fallbackValidar(
                UUID.randomUUID(), "/path/img.jpg",
                new RuntimeException("503 Service Unavailable"));

        assertThat(result.pendiente()).isTrue();
        assertThat(result.valid()).isFalse();
        assertThat(result.score()).isEqualTo(0.0);
        assertThat(result.failedReasons()).isEmpty();
    }
}
