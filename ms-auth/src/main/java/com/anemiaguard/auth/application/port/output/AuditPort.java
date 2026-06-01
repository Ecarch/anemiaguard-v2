package com.anemiaguard.auth.application.port.output;

public interface AuditPort {

    void log(String action, String entity, Long entityId, Long actorId, String actorEmail,
             String ipAddress, Object oldValues, Object newValues);

    // Sobrecarga para acciones sin valores previos/nuevos (registro, logout)
    default void log(String action, String entity, Long entityId, Long actorId,
                     String actorEmail, String ipAddress) {
        log(action, entity, entityId, actorId, actorEmail, ipAddress, null, null);
    }
}
