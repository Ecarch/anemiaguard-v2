import 'package:flutter/material.dart';

import '../../../core/theme/camera_theme.dart';

/// Botón central de captura: anillo blanco + núcleo con degradado de marca.
/// Se encoge al presionar y vuelve cuando termina la captura.
class CaptureButton extends StatelessWidget {
  final VoidCallback onTap;
  final bool         isCapturing;
  final bool         isEnabled;

  const CaptureButton({
    super.key,
    required this.onTap,
    this.isCapturing = false,
    this.isEnabled   = true,
  });

  @override
  Widget build(BuildContext context) {
    return Semantics(
      label:   'Capturar',
      button:  true,
      enabled: isEnabled && !isCapturing,
      child: GestureDetector(
        onTap:    (isEnabled && !isCapturing) ? onTap : null,
        behavior: HitTestBehavior.opaque,
        child: AnimatedScale(
          scale:    isCapturing ? 0.86 : 1.0,
          duration: const Duration(milliseconds: 100),
          child: SizedBox(
            width:  76,
            height: 76,
            child: Stack(
              alignment: Alignment.center,
              children: [
                // Anillo exterior
                Container(
                  width:  76,
                  height: 76,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    border: Border.all(
                      color: Colors.white.withValues(alpha: isEnabled ? 0.88 : 0.30),
                      width: 3.0,
                    ),
                  ),
                ),
                // Núcleo con degradado
                AnimatedContainer(
                  duration: const Duration(milliseconds: 180),
                  width:  58,
                  height: 58,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    gradient: isEnabled
                        ? const LinearGradient(
                            begin:  Alignment.topLeft,
                            end:    Alignment.bottomRight,
                            colors: [
                              CameraTheme.captureGradientStart,
                              CameraTheme.captureGradientEnd,
                            ],
                          )
                        : null,
                    color:     isEnabled ? null : const Color(0x40FFFFFF),
                    boxShadow: isEnabled
                        ? [
                            BoxShadow(
                              color:       CameraTheme.captureGradientEnd.withValues(alpha: 0.55),
                              blurRadius:  18,
                              spreadRadius: 2,
                            ),
                          ]
                        : null,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
