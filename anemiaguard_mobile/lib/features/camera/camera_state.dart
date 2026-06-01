/// Estado completo de la pantalla de cámara.
/// Inmutable — todas las transiciones pasan por copyWith.

enum CameraStatus {
  initializing,    // esperando init del controller
  permissionDenied, // usuario denegó el permiso
  noCamera,        // dispositivo sin cámara trasera
  ready,           // cámara activa, esperando condiciones
  capturing,       // tomando foto (bloqueo breve)
  error,           // fallo de hardware o inicialización
}

enum LightQuality   { unknown, poor, good }
enum CenteringQuality { unknown, adjusting, centered }

class CameraState {
  final CameraStatus     status;
  final LightQuality     lightQuality;
  final CenteringQuality centeringQuality;
  final bool             flashEnabled;
  final bool             isCapturing;
  final String?          errorMessage;
  final String?          capturedImagePath;

  const CameraState({
    this.status           = CameraStatus.initializing,
    this.lightQuality     = LightQuality.unknown,
    this.centeringQuality = CenteringQuality.unknown,
    this.flashEnabled     = false,
    this.isCapturing      = false,
    this.errorMessage,
    this.capturedImagePath,
  });

  /// Condiciones óptimas: habilita captura automática.
  bool get isReadyToCapture =>
      status == CameraStatus.ready &&
      lightQuality == LightQuality.good &&
      centeringQuality == CenteringQuality.centered;

  CameraState copyWith({
    CameraStatus?     status,
    LightQuality?     lightQuality,
    CenteringQuality? centeringQuality,
    bool?             flashEnabled,
    bool?             isCapturing,
    String?           errorMessage,
    String?           capturedImagePath,
    bool              clearCapturedPath = false,
  }) {
    return CameraState(
      status:            status            ?? this.status,
      lightQuality:      lightQuality      ?? this.lightQuality,
      centeringQuality:  centeringQuality  ?? this.centeringQuality,
      flashEnabled:      flashEnabled      ?? this.flashEnabled,
      isCapturing:       isCapturing       ?? this.isCapturing,
      errorMessage:      errorMessage      ?? this.errorMessage,
      capturedImagePath: clearCapturedPath ? null : (capturedImagePath ?? this.capturedImagePath),
    );
  }
}
