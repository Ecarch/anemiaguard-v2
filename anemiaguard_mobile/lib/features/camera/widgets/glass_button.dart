import 'dart:ui';

import 'package:flutter/material.dart';

import '../../../core/theme/camera_theme.dart';

/// Botón circular con efecto vidrio (BackdropFilter blur + borde semitransparente).
/// Tamaño mínimo 48 px para cumplir objetivo táctil de accesibilidad.
class GlassButton extends StatelessWidget {
  final Widget       child;
  final VoidCallback? onTap;
  final double       size;
  final String?      semanticLabel;
  final bool         isActive;
  final Color?       activeColor;

  const GlassButton({
    super.key,
    required this.child,
    this.onTap,
    this.size         = 48,
    this.semanticLabel,
    this.isActive     = false,
    this.activeColor,
  });

  @override
  Widget build(BuildContext context) {
    final activeTint = activeColor ?? CameraTheme.flashActive;

    return Semantics(
      label:   semanticLabel,
      button:  true,
      enabled: onTap != null,
      child: GestureDetector(
        onTap:     onTap,
        behavior:  HitTestBehavior.opaque,
        child: SizedBox(
          width:  size,
          height: size,
          child: ClipOval(
            child: BackdropFilter(
              filter: ImageFilter.blur(sigmaX: 12, sigmaY: 12),
              child: Container(
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: isActive
                      ? activeTint.withValues(alpha: 0.20)
                      : CameraTheme.glassBg,
                  border: Border.all(
                    color: isActive
                        ? activeTint.withValues(alpha: 0.45)
                        : CameraTheme.glassBorder,
                    width: 1.0,
                  ),
                ),
                child: Center(child: child),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
