import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../../../core/theme/camera_theme.dart';
import '../camera_state.dart';

/// Overlay del visor: viñeta, brackets, óvalo cian con glow + respiración,
/// línea de escaneo, crosshair punteado.
/// Dibujado con CustomPainter sobre el feed de la cámara.
class CameraViewfinder extends StatefulWidget {
  final CameraState cameraState;

  const CameraViewfinder({super.key, required this.cameraState});

  @override
  State<CameraViewfinder> createState() => _CameraViewfinderState();
}

class _CameraViewfinderState extends State<CameraViewfinder>
    with TickerProviderStateMixin {
  late final AnimationController _breathCtrl;
  late final AnimationController _scanCtrl;
  late final Animation<double>   _breathAnim;
  late final Animation<double>   _scanAnim;

  @override
  void initState() {
    super.initState();

    _breathCtrl = AnimationController(
      vsync:    this,
      duration: const Duration(milliseconds: 2200),
    )..repeat(reverse: true);

    _scanCtrl = AnimationController(
      vsync:    this,
      duration: const Duration(milliseconds: 1800),
    )..repeat();

    _breathAnim = Tween<double>(begin: 0.0, end: 1.0).animate(
      CurvedAnimation(parent: _breathCtrl, curve: Curves.easeInOut),
    );
    _scanAnim = Tween<double>(begin: 0.0, end: 1.0).animate(
      CurvedAnimation(parent: _scanCtrl, curve: Curves.linear),
    );
  }

  @override
  void dispose() {
    _breathCtrl.dispose();
    _scanCtrl.dispose();
    super.dispose();
  }

  Color get _guideColor {
    final s = widget.cameraState;
    if (s.lightQuality == LightQuality.good &&
        s.centeringQuality == CenteringQuality.centered) {
      return CameraTheme.stateSuccess;
    }
    if (s.lightQuality == LightQuality.poor) {
      return CameraTheme.stateWarning;
    }
    return CameraTheme.scanAccent;
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: Listenable.merge([_breathAnim, _scanAnim]),
      builder: (_, __) => CustomPaint(
        painter: _ViewfinderPainter(
          breathValue:   _breathAnim.value,
          scanPosition:  _scanAnim.value,
          guideColor:    _guideColor,
        ),
        child: const SizedBox.expand(),
      ),
    );
  }
}

// ─────────────────────────────────────────────────────────────────────────────

class _ViewfinderPainter extends CustomPainter {
  final double breathValue;
  final double scanPosition;
  final Color  guideColor;

  const _ViewfinderPainter({
    required this.breathValue,
    required this.scanPosition,
    required this.guideColor,
  });

  @override
  void paint(Canvas canvas, Size size) {
    // Óvalo: centrado verticalmente en 48 %, 78 % de ancho, 40 % de alto
    final ovalRect = Rect.fromCenter(
      center: Offset(size.width / 2, size.height * 0.48),
      width:  size.width  * 0.78,
      height: size.height * 0.40,
    );

    _drawVignette(canvas, size);
    _drawCornerBrackets(canvas, ovalRect);
    _drawOvalGlow(canvas, ovalRect);
    _drawOval(canvas, ovalRect);
    _drawScanLine(canvas, ovalRect);
    _drawCrosshair(canvas, ovalRect);
  }

  // ── Viñeta ────────────────────────────────────────────────────────

  void _drawVignette(Canvas canvas, Size size) {
    final rect = Rect.fromLTWH(0, 0, size.width, size.height);
    canvas.drawRect(
      rect,
      Paint()
        ..shader = RadialGradient(
          center: Alignment.center,
          radius: 0.72,
          colors: [Colors.transparent, Colors.black.withValues(alpha: 0.58)],
          stops:  const [0.45, 1.0],
        ).createShader(rect),
    );
  }

  // ── Brackets esquina ──────────────────────────────────────────────

  void _drawCornerBrackets(Canvas canvas, Rect ovalRect) {
    const len     = 26.0;
    const radius  = 5.0;
    const strokeW = 2.5;
    final outer   = ovalRect.inflate(18);
    final paint   = Paint()
      ..color      = Colors.white.withValues(alpha: 0.82)
      ..style      = PaintingStyle.stroke
      ..strokeWidth = strokeW
      ..strokeCap  = StrokeCap.round;

    // 0=TL, 1=TR, 2=BL, 3=BR
    for (var q = 0; q < 4; q++) {
      final corner = [outer.topLeft, outer.topRight, outer.bottomLeft, outer.bottomRight][q];
      final dx = (q == 0 || q == 2) ?  1.0 : -1.0;
      final dy = (q == 0 || q == 1) ?  1.0 : -1.0;

      final path = Path()
        ..moveTo(corner.dx + dx * len, corner.dy)
        ..lineTo(corner.dx + dx * radius, corner.dy)
        ..quadraticBezierTo(corner.dx, corner.dy, corner.dx, corner.dy + dy * radius)
        ..lineTo(corner.dx, corner.dy + dy * len);

      canvas.drawPath(path, paint);
    }
  }

  // ── Glow del óvalo ────────────────────────────────────────────────

  void _drawOvalGlow(Canvas canvas, Rect ovalRect) {
    for (final blur in [22.0, 12.0, 6.0]) {
      canvas.drawOval(
        ovalRect,
        Paint()
          ..color      = guideColor.withValues(alpha: (0.12 + 0.08 * breathValue) * (1 - blur / 36))
          ..style      = PaintingStyle.stroke
          ..strokeWidth = 2.0
          ..maskFilter  = MaskFilter.blur(BlurStyle.normal, blur),
      );
    }
  }

  // ── Óvalo principal ───────────────────────────────────────────────

  void _drawOval(Canvas canvas, Rect ovalRect) {
    canvas.drawOval(
      ovalRect,
      Paint()
        ..color      = guideColor.withValues(alpha: 0.60 + 0.38 * breathValue)
        ..style      = PaintingStyle.stroke
        ..strokeWidth = 1.8,
    );
  }

  // ── Línea de escaneo ──────────────────────────────────────────────

  void _drawScanLine(Canvas canvas, Rect ovalRect) {
    final y = ovalRect.top + ovalRect.height * scanPosition;

    canvas.save();
    canvas.clipPath(Path()..addOval(ovalRect));

    // Línea con gradiente horizontal (fade en los extremos)
    canvas.drawLine(
      Offset(ovalRect.left,  y),
      Offset(ovalRect.right, y),
      Paint()
        ..shader = LinearGradient(
          colors: [
            Colors.transparent,
            guideColor.withValues(alpha: 0.90),
            Colors.transparent,
          ],
          stops: const [0.0, 0.5, 1.0],
        ).createShader(Rect.fromLTWH(ovalRect.left, y, ovalRect.width, 1))
        ..strokeWidth = 1.5
        ..maskFilter  = const MaskFilter.blur(BlurStyle.normal, 2),
    );

    // Cola de luz debajo de la línea
    canvas.drawRect(
      Rect.fromLTRB(ovalRect.left, y, ovalRect.right, y + 22),
      Paint()
        ..shader = LinearGradient(
          begin:  Alignment.topCenter,
          end:    Alignment.bottomCenter,
          colors: [guideColor.withValues(alpha: 0.09), Colors.transparent],
        ).createShader(Rect.fromLTWH(0, y, 1, 22)),
    );

    canvas.restore();
  }

  // ── Crosshair punteado + punto central ───────────────────────────

  void _drawCrosshair(Canvas canvas, Rect ovalRect) {
    final cx = ovalRect.center.dx;
    final cy = ovalRect.center.dy;
    final linePaint = Paint()
      ..color      = Colors.white.withValues(alpha: 0.28)
      ..strokeWidth = 1.0
      ..strokeCap  = StrokeCap.round;

    _drawDashedLine(canvas, Offset(cx - 22, cy), Offset(cx + 22, cy), 5.5, 4.5, linePaint);
    _drawDashedLine(canvas, Offset(cx, cy - 22), Offset(cx, cy + 22), 5.5, 4.5, linePaint);

    canvas.drawCircle(
      Offset(cx, cy),
      2.5,
      Paint()..color = guideColor.withValues(alpha: 0.72),
    );
  }

  void _drawDashedLine(Canvas canvas, Offset from, Offset to,
      double dashLen, double gapLen, Paint paint) {
    final dx  = to.dx - from.dx;
    final dy  = to.dy - from.dy;
    final len = math.sqrt(dx * dx + dy * dy);
    final nx  = dx / len;
    final ny  = dy / len;
    var d = 0.0;
    var drawing = true;

    while (d < len) {
      final p1 = Offset(from.dx + nx * d, from.dy + ny * d);
      d += drawing ? dashLen : gapLen;
      final p2 = Offset(from.dx + nx * math.min(d, len), from.dy + ny * math.min(d, len));
      if (drawing) canvas.drawLine(p1, p2, paint);
      drawing = !drawing;
    }
  }

  @override
  bool shouldRepaint(_ViewfinderPainter old) =>
      old.breathValue  != breathValue  ||
      old.scanPosition != scanPosition ||
      old.guideColor   != guideColor;
}
