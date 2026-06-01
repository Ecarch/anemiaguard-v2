package com.example;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Minimal boot class at the com.example root so @WebMvcTest tests in
 * sub-packages (com.example.person.*) can discover a @SpringBootConfiguration.
 * AuthApplication in com.example.auth also works for tests under that package.
 */
@SpringBootApplication(scanBasePackages = "com.example")
public class TestMain {}
