package com.anemiaguard;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Minimal boot class at the com.example root so @WebMvcTest tests in
 * sub-packages (com.anemiaguard.person.*) can discover a @SpringBootConfiguration.
 * AuthApplication in com.anemiaguard.auth also works for tests under that package.
 */
@SpringBootApplication(scanBasePackages = "com.anemiaguard")
public class TestMain {}
