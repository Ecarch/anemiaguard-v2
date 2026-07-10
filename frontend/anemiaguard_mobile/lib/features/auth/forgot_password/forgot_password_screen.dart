import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'forgot_password_notifier.dart';

class ForgotPasswordScreen extends ConsumerStatefulWidget {
  const ForgotPasswordScreen({super.key});

  @override
  ConsumerState<ForgotPasswordScreen> createState() =>
      _ForgotPasswordScreenState();
}

class _ForgotPasswordScreenState extends ConsumerState<ForgotPasswordScreen> {
  final _formKey  = GlobalKey<FormState>();
  final _emailCtrl = TextEditingController();

  static final _emailRx = RegExp(
      r'^[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}$');

  @override
  void dispose() {
    _emailCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state   = ref.watch(forgotPasswordProvider);
    final sent    = state is AsyncData<bool> && state.value;
    final loading = state is AsyncLoading;

    ref.listen<AsyncValue<bool>>(forgotPasswordProvider, (_, next) {
      if (next is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content:         Text(next.error.toString()),
            backgroundColor: const Color(0xFFEF4444),
          ),
        );
      }
    });

    return Scaffold(
      appBar: AppBar(leading: const BackButton()),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: 52, height: 52,
                decoration: BoxDecoration(
                  color:        AppColors.primaryLight,
                  borderRadius: BorderRadius.circular(15),
                ),
                child: const Icon(Icons.lock_outline,
                    color: AppColors.primary, size: 24),
              ),
              const SizedBox(height: 20),
              const Text('¿Olvidaste tu contraseña?',
                  style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800,
                      color: AppColors.textPrimary, letterSpacing: -0.4)),
              const SizedBox(height: 8),
              const Text(
                'Ingresa tu correo y te enviaremos un enlace de restablecimiento.',
                style: TextStyle(fontSize: 14, color: AppColors.textSecondary, height: 1.6),
              ),
              const SizedBox(height: 28),
              if (!sent) ...[
                Form(
                  key: _formKey,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text('Correo institucional',
                          style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                              color: AppColors.textPrimary)),
                      const SizedBox(height: 6),
                      TextFormField(
                        controller:   _emailCtrl,
                        keyboardType: TextInputType.emailAddress,
                        decoration:   const InputDecoration(hintText: 'usuario@desco.org'),
                        autovalidateMode: AutovalidateMode.onUserInteraction,
                        validator: (v) {
                          final t = v?.trim() ?? '';
                          if (t.isEmpty) return 'El correo es requerido';
                          if (!_emailRx.hasMatch(t)) return 'Formato inválido (usuario@dominio.com)';
                          return null;
                        },
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 24),
                ElevatedButton(
                  onPressed: loading
                      ? null
                      : () {
                          if (!(_formKey.currentState?.validate() ?? false)) return;
                          ref.read(forgotPasswordProvider.notifier)
                              .send(_emailCtrl.text.trim());
                        },
                  child: loading
                      ? const SizedBox(width: 22, height: 22,
                          child: CircularProgressIndicator(
                              strokeWidth: 2.5, color: Colors.white))
                      : const Text('Enviar enlace'),
                ),
              ] else ...[
                Container(
                  padding:    const EdgeInsets.all(16),
                  decoration: BoxDecoration(
                    color:        const Color(0xFFF0FDF4),
                    borderRadius: BorderRadius.circular(14),
                    border:       Border.all(color: const Color(0xFFBBF7D0)),
                  ),
                  child: Row(
                    children: [
                      Container(
                        width: 32, height: 32,
                        decoration: BoxDecoration(
                          color:        const Color(0xFF10B981).withValues(alpha: 0.15),
                          borderRadius: BorderRadius.circular(8),
                        ),
                        child: const Icon(Icons.check,
                            color: Color(0xFF10B981), size: 16),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text('Enlace enviado',
                                style: TextStyle(fontSize: 13,
                                    fontWeight: FontWeight.w700,
                                    color: Color(0xFF166534))),
                            const SizedBox(height: 2),
                            Text(
                              'Revisa tu bandeja en ${_emailCtrl.text}',
                              style: const TextStyle(
                                  fontSize: 12, color: Color(0xFF16A34A)),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 24),
                ElevatedButton(
                  onPressed: () => context.go('/login'),
                  child: const Text('Volver al login'),
                ),
              ],
              const SizedBox(height: 12),
              if (!sent)
                const Center(
                  child: Text(
                    'El enlace expira en 30 minutos',
                    style: TextStyle(fontSize: 12, color: AppColors.textMuted),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}
