import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'register_notifier.dart';

class RegisterScreen extends ConsumerWidget {
  const RegisterScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(registerProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Nueva cuenta'),
        leading: state.step == 0
            ? BackButton(onPressed: () => context.pop())
            : BackButton(
                onPressed: () =>
                    ref.read(registerProvider.notifier).prevStep()),
      ),
      body: Column(
        children: [
          _StepIndicator(currentStep: state.step),
          Expanded(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 220),
              child: switch (state.step) {
                0 => const _Step1(key: ValueKey(0)),
                1 => const _Step2(key: ValueKey(1)),
                _ => const _Step3(key: ValueKey(2)),
              },
            ),
          ),
        ],
      ),
    );
  }
}

class _StepIndicator extends StatelessWidget {
  final int currentStep;
  const _StepIndicator({required this.currentStep});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 14),
      child: Row(
        children: List.generate(5, (i) {
          if (i.isOdd) {
            final filled = currentStep > i ~/ 2;
            return Expanded(
              child: Container(
                height: 2,
                color: filled ? AppColors.clinical : AppColors.border,
              ),
            );
          }
          final stepIdx = i ~/ 2;
          final done   = currentStep > stepIdx;
          final active = currentStep == stepIdx;
          return Container(
            width: 28, height: 28,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: done   ? AppColors.clinical
                   : active ? AppColors.primary
                   : AppColors.border,
            ),
            child: Center(
              child: done
                  ? const Icon(Icons.check, size: 14, color: Colors.white)
                  : Text(
                      '${stepIdx + 1}',
                      style: TextStyle(
                        fontSize:   12,
                        fontWeight: FontWeight.w700,
                        color:      active ? Colors.white : AppColors.textMuted,
                      ),
                    ),
            ),
          );
        }),
      ),
    );
  }
}

class _Step1 extends ConsumerStatefulWidget {
  const _Step1({super.key});

  @override
  ConsumerState<_Step1> createState() => _Step1State();
}

class _Step1State extends ConsumerState<_Step1> {
  late final TextEditingController _nombres;
  late final TextEditingController _apellidos;
  late final TextEditingController _zona;

  @override
  void initState() {
    super.initState();
    final form = ref.read(registerProvider).form;
    _nombres   = TextEditingController(text: form.nombres);
    _apellidos = TextEditingController(text: form.apellidos);
    _zona      = TextEditingController(text: form.zona);
  }

  @override
  void dispose() {
    _nombres.dispose(); _apellidos.dispose(); _zona.dispose();
    super.dispose();
  }

  void _next() {
    if (_nombres.text.isEmpty || _apellidos.text.isEmpty || _zona.text.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Completa todos los campos')),
      );
      return;
    }
    ref.read(registerProvider.notifier).updateForm(
      ref.read(registerProvider).form.copyWith(
        nombres:   _nombres.text.trim(),
        apellidos: _apellidos.text.trim(),
        zona:      _zona.text.trim(),
      ),
    );
    ref.read(registerProvider.notifier).nextStep();
  }

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Paso 1 de 3 · Datos personales',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600,
                  color: AppColors.primary)),
          const SizedBox(height: 20),
          _Field(label: 'Nombre(s)', controller: _nombres, hint: 'Eduardo'),
          const SizedBox(height: 14),
          _Field(label: 'Apellidos', controller: _apellidos, hint: 'Carrión López'),
          const SizedBox(height: 14),
          _Field(label: 'Zona o establecimiento', controller: _zona, hint: 'Lima Norte'),
          const SizedBox(height: 28),
          ElevatedButton(onPressed: _next, child: const Text('Continuar →')),
        ],
      ),
    );
  }
}

class _Step2 extends ConsumerStatefulWidget {
  const _Step2({super.key});

  @override
  ConsumerState<_Step2> createState() => _Step2State();
}

class _Step2State extends ConsumerState<_Step2> {
  late final TextEditingController _email;
  late final TextEditingController _password;
  bool _showPwd = false;

  @override
  void initState() {
    super.initState();
    final form = ref.read(registerProvider).form;
    _email    = TextEditingController(text: form.email);
    _password = TextEditingController(text: form.password);
  }

  @override
  void dispose() {
    _email.dispose(); _password.dispose();
    super.dispose();
  }

  void _next() {
    final emailRx = RegExp(r'^[\w\.-]+@[\w\.-]+\.\w+$');
    if (!emailRx.hasMatch(_email.text)) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Correo no válido')),
      );
      return;
    }
    if (_password.text.length < 6) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Mínimo 6 caracteres')),
      );
      return;
    }
    ref.read(registerProvider.notifier).updateForm(
      ref.read(registerProvider).form.copyWith(
        email:    _email.text.trim(),
        password: _password.text,
      ),
    );
    ref.read(registerProvider.notifier).nextStep();
  }

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Paso 2 de 3 · Credenciales',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600,
                  color: AppColors.primary)),
          const SizedBox(height: 20),
          _Field(label: 'Correo institucional', controller: _email,
              hint: 'usuario@desco.org', keyboard: TextInputType.emailAddress),
          const SizedBox(height: 14),
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Contraseña',
                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                      color: AppColors.textPrimary)),
              const SizedBox(height: 6),
              TextField(
                controller:  _password,
                obscureText: !_showPwd,
                decoration:  InputDecoration(
                  hintText: 'Mínimo 6 caracteres',
                  suffixIcon: IconButton(
                    icon: Icon(_showPwd ? Icons.visibility_off : Icons.visibility,
                        color: AppColors.textMuted),
                    onPressed: () => setState(() => _showPwd = !_showPwd),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 28),
          ElevatedButton(onPressed: _next, child: const Text('Continuar →')),
        ],
      ),
    );
  }
}

class _Step3 extends ConsumerWidget {
  const _Step3({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state   = ref.watch(registerProvider);
    final form    = state.form;
    final loading = state.submitState is AsyncLoading;

    Future<void> submit() async {
      if (!form.consentimiento) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Acepta el consentimiento para continuar')),
        );
        return;
      }
      final email = await ref.read(registerProvider.notifier).submit();
      if (email != null && context.mounted) {
        context.pushReplacement('/verify-email', extra: email);
      } else if (state.submitState is AsyncError && context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text((state.submitState as AsyncError).error.toString()),
            backgroundColor: const Color(0xFFEF4444),
          ),
        );
      }
    }

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Paso 3 de 3 · Confirmar',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600,
                  color: AppColors.primary)),
          const SizedBox(height: 20),
          const Text('Rol en el programa',
              style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 8),
          Row(
            children: ['PROMOTOR', 'MEDICO'].map((r) {
              final selected = form.role == r;
              return Padding(
                padding: const EdgeInsets.only(right: 10),
                child: GestureDetector(
                  onTap: () => ref.read(registerProvider.notifier).updateForm(
                    form.copyWith(role: r),
                  ),
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 10),
                    decoration: BoxDecoration(
                      color:        selected ? AppColors.primaryLight : AppColors.surfacePage,
                      borderRadius: BorderRadius.circular(10),
                      border:       Border.all(
                        color: selected ? AppColors.primary : AppColors.border,
                        width: selected ? 1.5 : 1,
                      ),
                    ),
                    child: Text(r,
                        style: TextStyle(
                          fontSize:   13,
                          fontWeight: FontWeight.w700,
                          color:      selected ? AppColors.primary : AppColors.textSecondary,
                        )),
                  ),
                ),
              );
            }).toList(),
          ),
          const SizedBox(height: 20),
          GestureDetector(
            onTap: () => ref.read(registerProvider.notifier).updateForm(
              form.copyWith(consentimiento: !form.consentimiento),
            ),
            child: Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color:        form.consentimiento
                    ? const Color(0xFFF0FDF4)
                    : AppColors.surfacePage,
                borderRadius: BorderRadius.circular(12),
                border:       Border.all(
                  color: form.consentimiento
                      ? const Color(0xFF10B981)
                      : AppColors.border,
                ),
              ),
              child: Row(
                children: [
                  Icon(
                    form.consentimiento
                        ? Icons.check_box
                        : Icons.check_box_outline_blank,
                    color: form.consentimiento
                        ? const Color(0xFF10B981)
                        : AppColors.textMuted,
                  ),
                  const SizedBox(width: 10),
                  const Expanded(
                    child: Text(
                      'Acepto los términos de uso y el tratamiento de datos personales.',
                      style: TextStyle(fontSize: 12, color: AppColors.textSecondary, height: 1.5),
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 28),
          ElevatedButton(
            onPressed: loading ? null : submit,
            child: loading
                ? const SizedBox(width: 22, height: 22,
                    child: CircularProgressIndicator(strokeWidth: 2.5, color: Colors.white))
                : const Text('Crear cuenta'),
          ),
        ],
      ),
    );
  }
}

class _Field extends StatelessWidget {
  final String               label;
  final TextEditingController controller;
  final String               hint;
  final TextInputType        keyboard;

  const _Field({
    required this.label,
    required this.controller,
    required this.hint,
    this.keyboard = TextInputType.text,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label,
            style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                color: AppColors.textPrimary)),
        const SizedBox(height: 6),
        TextField(
          controller:   controller,
          keyboardType: keyboard,
          decoration:   InputDecoration(hintText: hint),
        ),
      ],
    );
  }
}
