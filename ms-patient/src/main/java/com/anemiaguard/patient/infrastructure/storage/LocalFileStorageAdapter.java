package com.anemiaguard.patient.infrastructure.storage;

import com.anemiaguard.patient.application.port.ImageStorage;
import com.anemiaguard.patient.domain.shared.DomainException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
@Slf4j
public class LocalFileStorageAdapter implements ImageStorage {

    @Value("${storage.local.path:./uploads/conjuntiva}")
    private String basePath;

    @Override
    public String store(byte[] imageBytes, String filenameHash) {
        try {
            Path dir = Paths.get(basePath);
            Files.createDirectories(dir);
            Path target = dir.resolve(filenameHash + ".jpg");
            Files.write(target, imageBytes);
            log.debug("Imagen guardada: {}", target.toAbsolutePath());
            return target.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new DomainException("storage.error",
                    "Error al guardar imagen: " + e.getMessage());
        }
    }
}
