import 'package:flutter/material.dart';

/// Tokens del tema oscuro de la pantalla de cámara.
/// Nunca mezclar con AppColors del tema claro.
class CameraTheme {
  const CameraTheme._();

  // ── Fondo ────────────────────────────────────
  static const background = Color(0xFF000000);

  // ── Acento guía / escaneo (cian) ─────────────
  static const scanAccent     = Color(0xFF34D0FF);
  static const scanAccentDeep = Color(0xFF0F9BD4);

  // ── Botón de captura (degradado de marca) ─────
  static const captureGradientStart = Color(0xFF4C63E6);
  static const captureGradientEnd   = Color(0xFF2B3FC4);

  // ── Estados de calidad ───────────────────────
  static const stateSuccess = Color(0xFF22C55E);
  static const stateWarning = Color(0xFFF5A623);

  // ── Texto ────────────────────────────────────
  static const textPrimary   = Color(0xFFEAF1FF);
  static const textSecondary = Color(0xFF9FB0CC);

  // ── Botones glass ────────────────────────────
  static const glassBg     = Color(0x1AFFFFFF); // 10 % blanco
  static const glassBorder = Color(0x29FFFFFF); // 16 % blanco

  // ── Flash activo (ámbar) ─────────────────────
  static const flashActive = Color(0xFFF5A623);
}
