import 'package:camera/camera.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/camera_theme.dart';
import 'camera_notifier.dart';
import 'camera_state.dart';
import 'widgets/camera_viewfinder.dart';
import 'widgets/capture_button.dart';
import 'widgets/glass_button.dart';
import 'widgets/status_chip.dart';

typedef OnImageCaptured = void Function(String imagePath);

/// Pantalla completa de captura de conjuntiva ocular.
/// Gestiona 6 estados: initializing / permissionDenied / noCamera /
///                     ready / capturing / error.
class CameraScreen extends ConsumerStatefulWidget {
  final OnImageCaptured? onImageCaptured;
  final VoidCallback?    onClose;

  const CameraScreen({super.key, this.onImageCaptured, this.onClose});

  @override
  ConsumerState<CameraScreen> createState() => _CameraScreenState();
}

class _CameraScreenState extends ConsumerState<CameraScreen>
    with SingleTickerProviderStateMixin {
  late final AnimationController _flashCtrl;
  late final Animation<double>   _flashAnim;

  @override
  void initState() {
    super.initState();
    _flashCtrl = AnimationController(
      vsync:    this,
      duration: const Duration(milliseconds: 90),
    );
    _flashAnim = Tween<double>(begin: 0, end: 1).animate(
      CurvedAnimation(parent: _flashCtrl, curve: Curves.easeOut),
    );
  }

  @override
  void dispose() {
    _flashCtrl.dispose();
    super.dispose();
  }

  Future<void> _handleCapture() async {
    await ref.read(cameraProvider.notifier).capture();
    await _flashCtrl.forward();
    await _flashCtrl.reverse();
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(cameraProvider);

    // Navegar al obtener imagen capturada
    ref.listen<CameraState>(cameraProvider, (prev, next) {
      if (next.capturedImagePath != null &&
          prev?.capturedImagePath != next.capturedImagePath) {
        widget.onImageCaptured?.call(next.capturedImagePath!);
      }
    });

    return Scaffold(
      backgroundColor: Colors.black,
      body: switch (state.status) {
        CameraStatus.initializing    => const _LoadingView(),
        CameraStatus.permissionDenied => _PermissionDeniedView(
            onOpenSettings: () =>
                ref.read(cameraProvider.notifier).launchAppSettings(),
          ),
        CameraStatus.noCamera => const _NoCameraView(),
        CameraStatus.error    => _ErrorView(
            message: state.errorMessage ?? 'Error desconocido',
            onRetry: () =>
                ref.read(cameraProvider.notifier).retryInitialization(),
          ),
        _ => _CameraLiveView(
            state:         state,
            controller:    ref.read(cameraProvider.notifier).controller,
            flashAnim:     _flashAnim,
            onCapture:     _handleCapture,
            onGallery:     () => ref.read(cameraProvider.notifier).pickFromGallery(),
            onToggleFlash: () => ref.read(cameraProvider.notifier).toggleFlash(),
            onClose: widget.onClose ?? () => Navigator.of(context).maybePop(),
          ),
      },
    );
  }
}

// ═════════════════════════════════════════════════════════════════════════════
// Vista principal (ready / capturing)
// ═════════════════════════════════════════════════════════════════════════════

class _CameraLiveView extends StatelessWidget {
  final CameraState         state;
  final CameraController?   controller;
  final Animation<double>   flashAnim;
  final AsyncCallback       onCapture;
  final VoidCallback        onGallery;
  final VoidCallback        onToggleFlash;
  final VoidCallback        onClose;

  const _CameraLiveView({
    required this.state,
    required this.controller,
    required this.flashAnim,
    required this.onCapture,
    required this.onGallery,
    required this.onToggleFlash,
    required this.onClose,
  });

  @override
  Widget build(BuildContext context) {
    return Stack(
      fit: StackFit.expand,
      children: [
        // 1. Feed de cámara
        if (controller != null && controller!.value.isInitialized)
          CameraPreview(controller!)
        else
          const ColoredBox(color: Colors.black),

        // 2. Overlay del visor (óvalo, brackets, escaneo)
        CameraViewfinder(cameraState: state),

        // 3. Destello de captura (overlay blanco)
        FadeTransition(
          opacity: flashAnim,
          child:   const ColoredBox(color: Colors.white),
        ),

        // 4. Barra superior
        Positioned(
          top: 0, left: 0, right: 0,
          child: _TopBar(
            flashEnabled:  state.flashEnabled,
            onClose:       onClose,
            onToggleFlash: onToggleFlash,
          ),
        ),

        // 5. Guía de texto + chips de estado
        Positioned(
          left: 0, right: 0, bottom: 152,
          child: _StatusSection(state: state),
        ),

        // 6. Controles inferiores
        Positioned(
          left: 0, right: 0, bottom: 0,
          child: _BottomControls(
            state:     state,
            onCapture: onCapture,
            onGallery: onGallery,
          ),
        ),
      ],
    );
  }
}

// ─── Barra superior ──────────────────────────────────────────────────────────

class _TopBar extends StatelessWidget {
  final bool         flashEnabled;
  final VoidCallback onClose;
  final VoidCallback onToggleFlash;

  const _TopBar({
    required this.flashEnabled,
    required this.onClose,
    required this.onToggleFlash,
  });

  @override
  Widget build(BuildContext context) {
    final topPad = MediaQuery.of(context).padding.top;

    return Padding(
      padding: EdgeInsets.fromLTRB(20, topPad + 10, 20, 10),
      child: Row(
        children: [
          GlassButton(
            semanticLabel: 'Cerrar',
            onTap:         onClose,
            child: const Icon(Icons.close, color: CameraTheme.textPrimary, size: 20),
          ),
          const Expanded(
            child: Column(
              children: [
                Text(
                  'Conjuntiva ocular',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color:        CameraTheme.textPrimary,
                    fontSize:     15,
                    fontWeight:   FontWeight.w700,
                    letterSpacing: -0.25,
                  ),
                ),
                SizedBox(height: 2),
                Text(
                  'Mantén la cámara estable',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color:     CameraTheme.textSecondary,
                    fontSize:  11,
                    fontWeight: FontWeight.w400,
                  ),
                ),
              ],
            ),
          ),
          GlassButton(
            semanticLabel: flashEnabled ? 'Apagar flash' : 'Encender flash',
            isActive:      flashEnabled,
            activeColor:   CameraTheme.flashActive,
            onTap:         onToggleFlash,
            child: Icon(
              flashEnabled ? Icons.flash_on : Icons.flash_off,
              color: flashEnabled ? CameraTheme.flashActive : CameraTheme.textPrimary,
              size: 20,
            ),
          ),
        ],
      ),
    );
  }
}

// ─── Sección de estado (texto + chips) ───────────────────────────────────────

class _StatusSection extends StatelessWidget {
  final CameraState state;
  const _StatusSection({required this.state});

  @override
  Widget build(BuildContext context) {
    final lightGood = state.lightQuality     == LightQuality.good;
    final centered  = state.centeringQuality == CenteringQuality.centered;

    return Column(
      children: [
        const Text(
          'Alinea el ojo dentro del óvalo',
          style: TextStyle(
            color:       CameraTheme.textPrimary,
            fontSize:    14,
            fontWeight:  FontWeight.w600,
            letterSpacing: -0.1,
          ),
        ),
        const SizedBox(height: 10),
        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            StatusChip(
              label:     lightGood ? 'Buena luz'  : 'Luz baja',
              isGood:    lightGood,
              isPulsing: !lightGood,
            ),
            const SizedBox(width: 8),
            StatusChip(
              label:     centered ? 'Centrado' : 'Centrando',
              isGood:    centered,
              isPulsing: !centered,
            ),
          ],
        ),
      ],
    );
  }
}

// ─── Controles inferiores ─────────────────────────────────────────────────────

class _BottomControls extends StatelessWidget {
  final CameraState   state;
  final AsyncCallback onCapture;
  final VoidCallback  onGallery;

  const _BottomControls({
    required this.state,
    required this.onCapture,
    required this.onGallery,
  });

  @override
  Widget build(BuildContext context) {
    final bottomPad = MediaQuery.of(context).padding.bottom;

    return Container(
      padding: EdgeInsets.fromLTRB(28, 18, 28, 22 + bottomPad),
      child: Row(
        mainAxisAlignment:  MainAxisAlignment.spaceBetween,
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          GlassButton(
            semanticLabel: 'Importar desde galería',
            onTap:         onGallery,
            child: const Icon(
              Icons.photo_library_outlined,
              color: CameraTheme.textPrimary,
              size:  22,
            ),
          ),
          CaptureButton(
            onTap:       onCapture,
            isCapturing: state.isCapturing,
            isEnabled:   state.status == CameraStatus.ready ||
                         state.status == CameraStatus.capturing,
          ),
          GlassButton(
            semanticLabel: 'Ajustes de cámara',
            onTap:         () {
              // TODO: abrir panel de ajustes de cámara (zoom, exposición, etc.)
            },
            child: const Icon(
              Icons.tune_outlined,
              color: CameraTheme.textPrimary,
              size:  22,
            ),
          ),
        ],
      ),
    );
  }
}

// ═════════════════════════════════════════════════════════════════════════════
// Vistas de estado alternativo
// ═════════════════════════════════════════════════════════════════════════════

class _LoadingView extends StatelessWidget {
  const _LoadingView();

  @override
  Widget build(BuildContext context) {
    return const Scaffold(
      backgroundColor: Colors.black,
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            SizedBox(
              width: 34, height: 34,
              child: CircularProgressIndicator(
                color:       CameraTheme.scanAccent,
                strokeWidth: 2.5,
              ),
            ),
            SizedBox(height: 16),
            Text(
              'Iniciando cámara…',
              style: TextStyle(color: CameraTheme.textSecondary, fontSize: 14),
            ),
          ],
        ),
      ),
    );
  }
}

class _PermissionDeniedView extends StatelessWidget {
  final VoidCallback onOpenSettings;
  const _PermissionDeniedView({required this.onOpenSettings});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.black,
      body: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 36),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              width: 72, height: 72,
              decoration: BoxDecoration(
                color:        Colors.white10,
                borderRadius: BorderRadius.circular(22),
              ),
              child: const Icon(
                Icons.camera_alt_outlined,
                color: CameraTheme.textSecondary,
                size:  32,
              ),
            ),
            const SizedBox(height: 20),
            const Text(
              'Se necesita acceso a la cámara',
              style: TextStyle(
                color:      CameraTheme.textPrimary,
                fontSize:   17,
                fontWeight: FontWeight.w700,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 8),
            const Text(
              'Para capturar la conjuntiva ocular, activa el permiso de cámara en los ajustes del sistema.',
              style: TextStyle(
                color:    CameraTheme.textSecondary,
                fontSize: 13,
                height:   1.65,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 28),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: onOpenSettings,
                style: ElevatedButton.styleFrom(
                  backgroundColor: const Color(0xFF2B3FC4),
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.symmetric(vertical: 15),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14),
                  ),
                ),
                child: const Text(
                  'Abrir ajustes del sistema',
                  style: TextStyle(fontWeight: FontWeight.w700, fontSize: 14),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _NoCameraView extends StatelessWidget {
  const _NoCameraView();

  @override
  Widget build(BuildContext context) {
    return const Scaffold(
      backgroundColor: Colors.black,
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.camera_alt_outlined, color: CameraTheme.textSecondary, size: 48),
            SizedBox(height: 16),
            Text(
              'Sin cámara disponible',
              style: TextStyle(
                color: CameraTheme.textPrimary, fontSize: 16, fontWeight: FontWeight.w600,
              ),
            ),
            SizedBox(height: 8),
            Text(
              'Este dispositivo no tiene cámara trasera.',
              style: TextStyle(color: CameraTheme.textSecondary, fontSize: 13),
            ),
          ],
        ),
      ),
    );
  }
}

class _ErrorView extends StatelessWidget {
  final String       message;
  final VoidCallback onRetry;
  const _ErrorView({required this.message, required this.onRetry});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.black,
      body: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 36),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            const Icon(Icons.error_outline, color: Color(0xFFEF4444), size: 48),
            const SizedBox(height: 16),
            const Text(
              'Error al iniciar la cámara',
              style: TextStyle(
                color: CameraTheme.textPrimary, fontSize: 16, fontWeight: FontWeight.w700,
              ),
            ),
            const SizedBox(height: 8),
            Text(
              message,
              style: const TextStyle(color: CameraTheme.textSecondary, fontSize: 12),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 24),
            TextButton(
              onPressed: onRetry,
              child: const Text(
                'Reintentar',
                style: TextStyle(
                  color:      CameraTheme.scanAccent,
                  fontWeight: FontWeight.w700,
                  fontSize:   14,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
