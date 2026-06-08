import 'package:flutter/material.dart';

import '../../../core/theme/camera_theme.dart';

/// Chip de estado con LED de color + etiqueta de texto.
/// Cuando [isPulsing] es true el LED parpadea (estado de transición).
/// Usa liveRegion para accesibilidad: los cambios se anuncian.
class StatusChip extends StatefulWidget {
  final String label;
  final bool   isGood;
  final bool   isPulsing;

  const StatusChip({
    super.key,
    required this.label,
    required this.isGood,
    this.isPulsing = false,
  });

  @override
  State<StatusChip> createState() => _StatusChipState();
}

class _StatusChipState extends State<StatusChip>
    with SingleTickerProviderStateMixin {
  late final AnimationController _pulse;
  late final Animation<double>   _opacity;

  @override
  void initState() {
    super.initState();
    _pulse = AnimationController(
      vsync:    this,
      duration: const Duration(milliseconds: 650),
    )..repeat(reverse: true);

    _opacity = Tween<double>(begin: 0.35, end: 1.0).animate(
      CurvedAnimation(parent: _pulse, curve: Curves.easeInOut),
    );
  }

  @override
  void dispose() {
    _pulse.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dotColor = widget.isGood ? CameraTheme.stateSuccess : CameraTheme.stateWarning;

    return Semantics(
      label:      widget.label,
      liveRegion: true,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
        decoration: BoxDecoration(
          color:        Colors.black.withValues(alpha: 0.50),
          borderRadius: BorderRadius.circular(999),
          border: Border.all(
            color: dotColor.withValues(alpha: 0.25),
            width: 1.0,
          ),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            AnimatedBuilder(
              animation: _opacity,
              builder: (_, __) => Opacity(
                opacity: widget.isPulsing ? _opacity.value : 1.0,
                child: Container(
                  width:  7,
                  height: 7,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: dotColor,
                    boxShadow: [
                      BoxShadow(
                        color:       dotColor.withValues(alpha: 0.65),
                        blurRadius:  6,
                        spreadRadius: 1,
                      ),
                    ],
                  ),
                ),
              ),
            ),
            const SizedBox(width: 7),
            Text(
              widget.label,
              style: const TextStyle(
                color:       CameraTheme.textPrimary,
                fontSize:    12,
                fontWeight:  FontWeight.w600,
                letterSpacing: 0.1,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
