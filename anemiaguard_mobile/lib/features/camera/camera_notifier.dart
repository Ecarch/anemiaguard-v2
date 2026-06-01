import 'dart:async';

import 'package:camera/camera.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:image_picker/image_picker.dart';
import 'package:permission_handler/permission_handler.dart' as ph;

import 'camera_state.dart';

final cameraProvider =
    StateNotifierProvider.autoDispose<CameraNotifier, CameraState>(
  (ref) => CameraNotifier(),
);

class CameraNotifier extends StateNotifier<CameraState> {
  CameraNotifier() : super(const CameraState()) {
    _initialize();
  }

  CameraController? _controller;
  Timer? _qualityTimer;

  // Cuenta de ticks consecutivos con condiciones óptimas.
  // 5 ticks × 100 ms = 500 ms sostenidos antes de auto-capturar.
  int _goodFrameCount = 0;
  static const _autoCaptureTicks = 5;

  // ── Demo / stub: simula progresión de estados en la UI ────────────
  // Eliminar cuando QualityAnalyzer tenga implementación real.
  int _stubTick = 0;
  static const _stubLightGoodTick  = 20; // luz OK después de ~2 s
  static const _stubCenterGoodTick = 40; // centrado OK después de ~4 s

  final _picker = ImagePicker();

  CameraController? get controller => _controller;

  // ─────────────────────────────────────────────────────────────────
  // Inicialización
  // ─────────────────────────────────────────────────────────────────

  Future<void> _initialize() async {
    // 1. Solicitar permiso
    final status = await ph.Permission.camera.request();
    if (!mounted) return;

    if (status.isDenied || status.isPermanentlyDenied) {
      state = state.copyWith(status: CameraStatus.permissionDenied);
      return;
    }

    // 2. Buscar cámara trasera
    try {
      final cameras = await availableCameras();
      if (!mounted) return;

      if (cameras.isEmpty) {
        state = state.copyWith(status: CameraStatus.noCamera);
        return;
      }

      final back = cameras.firstWhere(
        (c) => c.lensDirection == CameraLensDirection.back,
        orElse: () => cameras.first,
      );

      _controller = CameraController(
        back,
        ResolutionPreset.high,
        enableAudio: false,
        imageFormatGroup: ImageFormatGroup.jpeg,
      );

      await _controller!.initialize();
      if (!mounted) return;

      state = state.copyWith(
        status:           CameraStatus.ready,
        lightQuality:     LightQuality.poor,
        centeringQuality: CenteringQuality.adjusting,
      );

      _startQualityTimer();
    } catch (e) {
      if (!mounted) return;
      state = state.copyWith(
        status:       CameraStatus.error,
        errorMessage: e.toString(),
      );
    }
  }

  // ─────────────────────────────────────────────────────────────────
  // Monitor de calidad (100 ms)
  // ─────────────────────────────────────────────────────────────────

  void _startQualityTimer() {
    _qualityTimer = Timer.periodic(const Duration(milliseconds: 100), (_) {
      if (!mounted) return;
      _checkQuality();
    });
  }

  void _checkQuality() {
    _stubTick++;

    // TODO: reemplazar con llamadas a QualityAnalyzer cuando haya
    //       acceso a frames reales (CameraController.startImageStream).
    final lightGood  = _stubTick > _stubLightGoodTick;
    final eyeCentered = _stubTick > _stubCenterGoodTick;

    final newLight  = lightGood   ? LightQuality.good        : LightQuality.poor;
    final newCenter = eyeCentered ? CenteringQuality.centered : CenteringQuality.adjusting;

    if (state.lightQuality != newLight || state.centeringQuality != newCenter) {
      state = state.copyWith(lightQuality: newLight, centeringQuality: newCenter);
    }

    // Auto-captura: 500 ms sostenidos de condiciones óptimas
    if (lightGood && eyeCentered && state.status == CameraStatus.ready) {
      _goodFrameCount++;
      if (_goodFrameCount >= _autoCaptureTicks) {
        _goodFrameCount = 0;
        capture();
      }
    } else {
      _goodFrameCount = 0;
    }
  }

  // ─────────────────────────────────────────────────────────────────
  // Acciones públicas
  // ─────────────────────────────────────────────────────────────────

  Future<void> capture() async {
    if (_controller == null || !_controller!.value.isInitialized) return;
    if (state.isCapturing) return;

    state = state.copyWith(status: CameraStatus.capturing, isCapturing: true);
    HapticFeedback.mediumImpact();

    try {
      final file = await _controller!.takePicture();
      if (!mounted) return;
      state = state.copyWith(
        status:            CameraStatus.ready,
        isCapturing:       false,
        capturedImagePath: file.path,
      );
    } catch (e) {
      if (!mounted) return;
      state = state.copyWith(
        status:       CameraStatus.error,
        isCapturing:  false,
        errorMessage: e.toString(),
      );
    }
  }

  Future<void> pickFromGallery() async {
    final file = await _picker.pickImage(
      source:       ImageSource.gallery,
      imageQuality: 95,
    );
    if (file != null && mounted) {
      state = state.copyWith(capturedImagePath: file.path);
    }
  }

  void toggleFlash() {
    if (_controller == null || !_controller!.value.isInitialized) return;
    final enabled = !state.flashEnabled;
    _controller!.setFlashMode(enabled ? FlashMode.torch : FlashMode.off);
    state = state.copyWith(flashEnabled: enabled);
  }

  Future<void> launchAppSettings() => ph.openAppSettings();

  void retryInitialization() {
    _qualityTimer?.cancel();
    _controller?.dispose();
    _controller = null;
    _stubTick = 0;
    _goodFrameCount = 0;
    state = const CameraState();
    _initialize();
  }

  // ─────────────────────────────────────────────────────────────────
  // Dispose
  // ─────────────────────────────────────────────────────────────────

  @override
  void dispose() {
    _qualityTimer?.cancel();
    _controller?.dispose();
    super.dispose();
  }
}
