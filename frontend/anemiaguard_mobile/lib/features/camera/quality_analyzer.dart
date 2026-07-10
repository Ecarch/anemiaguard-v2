import 'package:camera/camera.dart';

/// Analiza frames de cámara para determinar calidad de captura.
///
/// TODOS LOS MÉTODOS SON STUBS.
/// Conectarlos a la UI ya funciona (el notifier los llama en cada tick).
/// Reemplazar con implementaciones reales cuando esté disponible:
///   - Luz:      google_mlkit_image_labeling o análisis manual del plano Y (YUV420)
///   - Centrado: google_mlkit_face_detection o modelo TFLite propio
class QualityAnalyzer {
  const QualityAnalyzer();

  // TODO: integrar detección real de brillo.
  // Implementación real sugerida:
  //   1. Obtener plano Y del CameraImage (YUV420, índice 0)
  //   2. Recorrer bytes y calcular media: sum / bytes.length
  //   3. Normalizar 0–255 → 0.0–1.0
  //   4. Umbral: < 0.25 = poor, >= 0.25 = good
  double estimateBrightness(CameraImage frame) {
    // Stub: siempre retorna "buena luz"
    return 0.8;
  }

  // TODO: integrar detección de ojo/centramiento.
  // Implementación sugerida:
  //   - google_mlkit_face_detection: detectar iris, comparar centro
  //     con centro del óvalo. Si distancia < umbral → centrado.
  //   - O modelo TFLite entrenado en crops de conjuntiva.
  bool isEyeCentered(CameraImage frame) {
    // Stub: siempre retorna false (usuario debe confirmar manualmente
    // o el stub de simulación en CameraNotifier lo gestiona)
    return false;
  }
}
