package com.anemiaguard.patient.application.port;

public interface ImageStorage {
    // Returns storage path (e.g., "s3://bucket/path/hash.jpg")
    String store(byte[] imageBytes, String filenameHash);
}
