import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'verify_email_notifier.dart';

class VerifyEmailScreen extends ConsumerStatefulWidget {
  final String email;
  const VerifyEmailScreen({super.key, required this.email});

  @override
  ConsumerState<VerifyEmailScreen> createState() => _VerifyEmailScreenState();
}

class _VerifyEmailScreenState extends ConsumerState<VerifyEmailScreen> {
  final List<TextEditingController> _ctrls =
      List.generate(6, (_) => TextEditingController());
  final List<FocusNode> _nodes = List.generate(6, (_) => FocusNode());

  String get _code => _ctrls.map((c) => c.text).join();

  @override
  void dispose() {
    for (final c in _ctrls) { c.dispose(); }
    for (final n in _nodes) { n.dispose(); }
    super.dispose();
  }

  void _onDigit(int index, String value) {
    if (value.length > 1) return;
    if (value.isNotEmpty && index < 5) {
      _nodes[index + 1].requestFocus();
    }
    setState(() {});
  }

  void _onBackspace(int index) {
    if (_ctrls[index].text.isEmpty && index > 0) {
      _nodes[index - 1].requestFocus();
      _ctrls[index - 1].clear();
    }
    setState(() {});
  }

  Future<void> _submit() async {
    await ref.read(verifyEmailProvider.notifier).verify(
      email: widget.email,
      code:  _code,
    );
  }

  @override
  Widget build(BuildContext context) {
    final state     = ref.watch(verifyEmailProvider);
    final isLoading = state is AsyncLoading;

    ref.listen<AsyncValue<bool>>(verifyEmailProvider, (_, next) {
      if (next is AsyncData && next.value == true) {
        context.go('/login');
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content:         Text('¡Cuenta verificada! Inicia sesión.'),
            backgroundColor: Color(0xFF10B981),
          ),
        );
      } else if (next is AsyncError) {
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
              const SizedBox(height: 12),
              const Text('Verifica tu correo',
                  style: TextStyle(fontSize: 24, fontWeight: FontWeight.w800,
                      color: AppColors.textPrimary, letterSpacing: -0.5)),
              const SizedBox(height: 8),
              Text.rich(
                TextSpan(
                  text: 'Enviamos un código de 6 dígitos a\n',
                  style: const TextStyle(fontSize: 14, color: AppColors.textSecondary),
                  children: [
                    TextSpan(
                      text:  widget.email,
                      style: const TextStyle(
                          fontWeight: FontWeight.w700, color: AppColors.textPrimary),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 32),
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: List.generate(6, (i) => _OtpBox(
                  controller:  _ctrls[i],
                  focusNode:   _nodes[i],
                  onChanged:   (v) => _onDigit(i, v),
                  onBackspace: () => _onBackspace(i),
                )),
              ),
              const SizedBox(height: 32),
              ElevatedButton(
                onPressed: (_code.length == 6 && !isLoading) ? _submit : null,
                child: isLoading
                    ? const SizedBox(width: 22, height: 22,
                        child: CircularProgressIndicator(strokeWidth: 2.5, color: Colors.white))
                    : const Text('Verificar código'),
              ),
              const SizedBox(height: 16),
              Center(
                child: TextButton(
                  onPressed: () {},
                  child: const Text('¿No llegó? Reenviar código',
                      style: TextStyle(color: AppColors.primary,
                          fontWeight: FontWeight.w600)),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _OtpBox extends StatelessWidget {
  final TextEditingController controller;
  final FocusNode             focusNode;
  final ValueChanged<String>  onChanged;
  final VoidCallback          onBackspace;

  const _OtpBox({
    required this.controller,
    required this.focusNode,
    required this.onChanged,
    required this.onBackspace,
  });

  @override
  Widget build(BuildContext context) {
    final hasValue = controller.text.isNotEmpty;

    return SizedBox(
      width: 46, height: 54,
      child: KeyboardListener(
        focusNode: FocusNode(),
        onKeyEvent: (event) {
          if (event is KeyDownEvent &&
              event.logicalKey == LogicalKeyboardKey.backspace) {
            onBackspace();
          }
        },
        child: TextField(
          controller:   controller,
          focusNode:    focusNode,
          textAlign:    TextAlign.center,
          keyboardType: TextInputType.number,
          maxLength:    1,
          inputFormatters: [FilteringTextInputFormatter.digitsOnly],
          onChanged:    onChanged,
          style: TextStyle(
            fontSize:   20,
            fontWeight: FontWeight.w800,
            color:      hasValue ? AppColors.primary : AppColors.textPrimary,
          ),
          decoration: InputDecoration(
            counterText: '',
            filled:      true,
            fillColor:   hasValue ? AppColors.primaryLight : null,
            enabledBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: BorderSide(
                color: hasValue ? AppColors.primary : AppColors.border,
                width: hasValue ? 1.5 : 1,
              ),
            ),
            focusedBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: const BorderSide(color: AppColors.primary, width: 2),
            ),
          ),
        ),
      ),
    );
  }
}
