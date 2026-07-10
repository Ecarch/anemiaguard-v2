import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'atender_notifier.dart';

class AtenderScreen extends ConsumerStatefulWidget {
  final String derivacionId;
  final String ninoNombre;

  const AtenderScreen({
    super.key,
    required this.derivacionId,
    required this.ninoNombre,
  });

  @override
  ConsumerState<AtenderScreen> createState() => _AtenderScreenState();
}

class _AtenderScreenState extends ConsumerState<AtenderScreen> {
  final _formKey    = GlobalKey<FormState>();
  final _centroCtrl = TextEditingController();

  static final _centroFmt = FilteringTextInputFormatter.allow(
      RegExp(r'[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ0-9\s\-./]'));
  static final _centroRx  = RegExp(
      r'^[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ0-9\s\-./]{3,100}$');

  @override
  void dispose() {
    _centroCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state     = ref.watch(atenderProvider);
    final isLoading = state.submitState is AsyncLoading;

    ref.listen<AtenderState>(atenderProvider, (_, next) {
      if (next.submitState is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
                (next.submitState as AsyncError).error.toString()),
            backgroundColor: AppColors.riskHigh,
          ),
        );
      }
    });

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Atender derivación'),
        backgroundColor: AppColors.surfaceCard,
      ),
      body: Form(
        key: _formKey,
        child: SingleChildScrollView(
        padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color:        AppColors.clinicalLight,
                borderRadius: BorderRadius.circular(12),
              ),
              child: Row(
                children: [
                  const Icon(Icons.child_care,
                      color: AppColors.clinical, size: 18),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      widget.ninoNombre.isNotEmpty
                          ? widget.ninoNombre
                          : 'ID: ${widget.derivacionId}',
                      style: const TextStyle(
                        fontSize:   14,
                        fontWeight: FontWeight.w700,
                        color:      AppColors.clinical,
                      ),
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 28),
            const Text(
              'Centro de salud',
              style: TextStyle(
                fontSize:   13,
                fontWeight: FontWeight.w600,
                color:      AppColors.textPrimary,
              ),
            ),
            const SizedBox(height: 8),
            TextFormField(
              controller:         _centroCtrl,
              textCapitalization: TextCapitalization.words,
              inputFormatters:    [_centroFmt, LengthLimitingTextInputFormatter(100)],
              autovalidateMode:   AutovalidateMode.onUserInteraction,
              decoration: const InputDecoration(
                hintText:   'Ej: CS San Juan de Miraflores',
                prefixIcon: Icon(Icons.local_hospital_outlined,
                    color: AppColors.textMuted),
              ),
              validator: (v) {
                final t = v?.trim() ?? '';
                if (t.isEmpty) return 'El centro de salud es requerido';
                if (!_centroRx.hasMatch(t)) return 'Mínimo 3 caracteres, solo letras y números';
                return null;
              },
            ),
            const SizedBox(height: 10),
            const Text(
              'Escribe el nombre del centro de salud al que se deriva al paciente.',
              style: TextStyle(
                  fontSize: 12, color: AppColors.textSecondary, height: 1.4),
            ),
            const SizedBox(height: 36),
            ElevatedButton.icon(
              onPressed: isLoading
                  ? null
                  : () async {
                      if (!(_formKey.currentState?.validate() ?? false)) return;
                      final ok = await ref
                          .read(atenderProvider.notifier)
                          .submit(
                            id:          widget.derivacionId,
                            centroSalud: _centroCtrl.text.trim(),
                          );
                      if (ok && context.mounted) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content:         Text('Derivación atendida ✓'),
                            backgroundColor: AppColors.riskLow,
                          ),
                        );
                        context.pop();
                      }
                    },
              icon: isLoading
                  ? const SizedBox(
                      width:  18,
                      height: 18,
                      child:  CircularProgressIndicator(
                          strokeWidth: 2, color: Colors.white))
                  : const Icon(Icons.check_circle_outline),
              label: Text(isLoading ? 'Guardando…' : 'Confirmar atención'),
              style: ElevatedButton.styleFrom(
                backgroundColor: AppColors.clinical,
                foregroundColor: Colors.white,
                minimumSize:     const Size.fromHeight(48),
                shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14)),
              ),
            ),
          ],
        ),
        ),
      ),
    );
  }
}
