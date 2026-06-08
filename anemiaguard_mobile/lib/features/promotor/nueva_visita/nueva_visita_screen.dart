import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:image_picker/image_picker.dart';
import '../../../core/theme/app_colors.dart';
import '../ninos/ninos_notifier.dart';
import 'nueva_visita_notifier.dart';

class NuevaVisitaScreen extends ConsumerStatefulWidget {
  const NuevaVisitaScreen({super.key});

  @override
  ConsumerState<NuevaVisitaScreen> createState() => _NuevaVisitaScreenState();
}

class _NuevaVisitaScreenState extends ConsumerState<NuevaVisitaScreen> {
  int _step = 0;
  final _pesoCtrl  = TextEditingController();
  final _tallaCtrl = TextEditingController();

  @override
  void dispose() {
    _pesoCtrl.dispose();
    _tallaCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(nuevaVisitaProvider);

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Nueva visita'),
        backgroundColor: AppColors.surfaceCard,
        leading: _step == 0
            ? BackButton(onPressed: () => context.go('/home'))
            : BackButton(onPressed: () => setState(() => _step--)),
      ),
      body: Column(
        children: [
          _StepBar(current: _step),
          Expanded(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 200),
              child: switch (_step) {
                0 => _Step1SelectNino(
                    key:    const ValueKey(0),
                    onNext: () => setState(() => _step = 1),
                  ),
                1 => _Step2Datos(
                    key:       const ValueKey(1),
                    pesoCtrl:  _pesoCtrl,
                    tallaCtrl: _tallaCtrl,
                    onNext:    () => setState(() => _step = 2),
                  ),
                _ => _Step3Imagen(
                    key:    const ValueKey(2),
                    state:  state,
                    onSave: () async {
                      ref.read(nuevaVisitaProvider.notifier)
                        ..setPeso(double.tryParse(_pesoCtrl.text))
                        ..setTalla(double.tryParse(_tallaCtrl.text));
                      final ok = await ref
                          .read(nuevaVisitaProvider.notifier)
                          .guardar();
                      if (ok && context.mounted) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content:         Text('Visita guardada offline ✓'),
                            backgroundColor: AppColors.riskLow,
                          ),
                        );
                        context.go('/home');
                      }
                    },
                  ),
              },
            ),
          ),
        ],
      ),
    );
  }
}

class _StepBar extends StatelessWidget {
  final int current;
  const _StepBar({required this.current});

  @override
  Widget build(BuildContext context) {
    const labels = ['Niño', 'Datos', 'Imagen'];
    return Container(
      color:   AppColors.surfaceCard,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
      child: Row(
        children: List.generate(5, (i) {
          if (i.isOdd) {
            return Expanded(
              child: Container(
                height: 2,
                color: current > i ~/ 2 ? AppColors.clinical : AppColors.border,
              ),
            );
          }
          final idx    = i ~/ 2;
          final done   = current > idx;
          final active = current == idx;
          return Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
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
                      : Text('${idx + 1}',
                          style: TextStyle(
                            fontSize:   11,
                            fontWeight: FontWeight.w700,
                            color: active ? Colors.white : AppColors.textMuted,
                          )),
                ),
              ),
              const SizedBox(height: 4),
              Text(labels[idx],
                  style: TextStyle(
                    fontSize:   10,
                    fontWeight: FontWeight.w600,
                    color: active ? AppColors.primary : AppColors.textMuted,
                  )),
            ],
          );
        }),
      ),
    );
  }
}

class _Step1SelectNino extends ConsumerStatefulWidget {
  final VoidCallback onNext;
  const _Step1SelectNino({super.key, required this.onNext});

  @override
  ConsumerState<_Step1SelectNino> createState() => _Step1State();
}

class _Step1State extends ConsumerState<_Step1SelectNino> {
  final _searchCtrl = TextEditingController();

  @override
  void dispose() {
    _searchCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final ninosState  = ref.watch(ninosProvider);
    final visitaState = ref.watch(nuevaVisitaProvider);
    final selected    = visitaState.ninoSeleccionado;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Selecciona el niño',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                      color: AppColors.textPrimary)),
              const SizedBox(height: 12),
              TextField(
                controller: _searchCtrl,
                onChanged:  ref.read(ninosProvider.notifier).search,
                decoration: InputDecoration(
                  hintText:   'Buscar…',
                  prefixIcon: const Icon(Icons.search, color: AppColors.textMuted),
                  filled:     true,
                  fillColor:  AppColors.surfaceCard,
                  border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(12),
                    borderSide: const BorderSide(color: AppColors.border),
                  ),
                  enabledBorder: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(12),
                    borderSide: const BorderSide(color: AppColors.border),
                  ),
                  focusedBorder: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(12),
                    borderSide: const BorderSide(color: AppColors.primary, width: 1.5),
                  ),
                  contentPadding: const EdgeInsets.symmetric(vertical: 12),
                ),
              ),
            ],
          ),
        ),
        Expanded(
          child: ninosState.isLoading
              ? const Center(child: CircularProgressIndicator())
              : ListView.builder(
                  padding:     const EdgeInsets.symmetric(horizontal: 20),
                  itemCount:   ninosState.filtered.length,
                  itemBuilder: (_, i) {
                    final nino       = ninosState.filtered[i];
                    final isSelected = selected?.id == nino.id;
                    return GestureDetector(
                      onTap: () => ref
                          .read(nuevaVisitaProvider.notifier)
                          .selectNino(nino),
                      child: Container(
                        margin:  const EdgeInsets.only(bottom: 8),
                        padding: const EdgeInsets.symmetric(
                            horizontal: 14, vertical: 12),
                        decoration: BoxDecoration(
                          color: isSelected
                              ? AppColors.primaryLight
                              : AppColors.surfaceCard,
                          borderRadius: BorderRadius.circular(12),
                          border: Border.all(
                            color: isSelected ? AppColors.primary : AppColors.border,
                            width: isSelected ? 1.5 : 1,
                          ),
                        ),
                        child: Row(
                          children: [
                            CircleAvatar(
                              radius:          18,
                              backgroundColor: isSelected
                                  ? AppColors.primary
                                  : AppColors.primaryLight,
                              child: Text(
                                nino.nombres.isNotEmpty
                                    ? nino.nombres[0].toUpperCase()
                                    : '?',
                                style: TextStyle(
                                  fontWeight: FontWeight.w800,
                                  color: isSelected
                                      ? Colors.white
                                      : AppColors.primary,
                                ),
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(nino.nombreCompleto,
                                      style: TextStyle(
                                        fontSize:   13,
                                        fontWeight: FontWeight.w700,
                                        color: isSelected
                                            ? AppColors.primary
                                            : AppColors.textPrimary,
                                      )),
                                  Text(nino.edadLabel,
                                      style: const TextStyle(fontSize: 11,
                                          color: AppColors.textSecondary)),
                                ],
                              ),
                            ),
                            if (isSelected)
                              const Icon(Icons.check_circle,
                                  color: AppColors.primary, size: 18),
                          ],
                        ),
                      ),
                    );
                  },
                ),
        ),
        Padding(
          padding: const EdgeInsets.all(20),
          child: ElevatedButton(
            onPressed: selected == null ? null : widget.onNext,
            child: const Text('Continuar →'),
          ),
        ),
      ],
    );
  }
}

class _Step2Datos extends ConsumerWidget {
  final TextEditingController pesoCtrl;
  final TextEditingController tallaCtrl;
  final VoidCallback          onNext;

  const _Step2Datos({
    super.key,
    required this.pesoCtrl,
    required this.tallaCtrl,
    required this.onNext,
  });

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final nino = ref.watch(nuevaVisitaProvider).ninoSeleccionado!;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color:        AppColors.primaryLight,
              borderRadius: BorderRadius.circular(12),
            ),
            child: Row(
              children: [
                const Icon(Icons.child_care, color: AppColors.primary, size: 18),
                const SizedBox(width: 8),
                Text(nino.nombreCompleto,
                    style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700,
                        color: AppColors.primary)),
              ],
            ),
          ),
          const SizedBox(height: 24),
          const Text('Datos antropométricos',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 6),
          const Text('Opcional — ingresa si los tienes disponibles',
              style: TextStyle(fontSize: 12, color: AppColors.textSecondary)),
          const SizedBox(height: 20),
          _DataField(label: 'Peso (kg)', hint: 'Ej: 10.5', ctrl: pesoCtrl,
              keyboard: const TextInputType.numberWithOptions(decimal: true)),
          const SizedBox(height: 14),
          _DataField(label: 'Talla (cm)', hint: 'Ej: 75.0', ctrl: tallaCtrl,
              keyboard: const TextInputType.numberWithOptions(decimal: true)),
          const SizedBox(height: 32),
          ElevatedButton(onPressed: onNext, child: const Text('Continuar →')),
        ],
      ),
    );
  }
}

class _DataField extends StatelessWidget {
  final String               label;
  final String               hint;
  final TextEditingController ctrl;
  final TextInputType        keyboard;

  const _DataField({
    required this.label,
    required this.hint,
    required this.ctrl,
    required this.keyboard,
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
            controller:   ctrl,
            keyboardType: keyboard,
            decoration:   InputDecoration(hintText: hint)),
      ],
    );
  }
}

class _Step3Imagen extends ConsumerWidget {
  final NuevaVisitaState state;
  final VoidCallback     onSave;
  static final _picker = ImagePicker();

  const _Step3Imagen({
    super.key,
    required this.state,
    required this.onSave,
  });

  Future<void> _pickImage(WidgetRef ref, ImageSource source) async {
    final file = await _picker.pickImage(source: source, imageQuality: 85);
    if (file != null) {
      ref.read(nuevaVisitaProvider.notifier).setImagePath(file.path);
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final hasImage  = state.imagePath != null;
    final isLoading = state.saveState is AsyncLoading;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Capturar conjuntiva',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 6),
          const Text(
            'Toma una fotografía de la conjuntiva ocular inferior del niño.',
            style: TextStyle(fontSize: 13, color: AppColors.textSecondary, height: 1.5),
          ),
          const SizedBox(height: 24),
          GestureDetector(
            onTap: () => _pickImage(ref, ImageSource.camera),
            child: Container(
              width:  double.infinity,
              height: 200,
              decoration: BoxDecoration(
                color:        hasImage ? AppColors.riskLowBg : AppColors.surfacePage,
                borderRadius: BorderRadius.circular(16),
                border:       Border.all(
                  color: hasImage ? AppColors.riskLow : AppColors.border,
                  width: hasImage ? 1.5 : 1,
                ),
              ),
              child: hasImage
                  ? Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        const Icon(Icons.check_circle,
                            color: AppColors.riskLow, size: 48),
                        const SizedBox(height: 8),
                        const Text('Imagen capturada ✓',
                            style: TextStyle(fontSize: 14, fontWeight: FontWeight.w700,
                                color: AppColors.riskLow)),
                        const SizedBox(height: 4),
                        Text(
                          state.imagePath!.split('/').last,
                          style: const TextStyle(fontSize: 11,
                              color: AppColors.textSecondary),
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                    )
                  : const Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Icon(Icons.camera_alt_outlined,
                            color: AppColors.textMuted, size: 48),
                        SizedBox(height: 8),
                        Text('Toca para capturar',
                            style: TextStyle(fontSize: 13,
                                color: AppColors.textSecondary)),
                      ],
                    ),
            ),
          ),
          const SizedBox(height: 14),
          Row(
            children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: () => _pickImage(ref, ImageSource.camera),
                  icon:      const Icon(Icons.camera_alt),
                  label:     const Text('Cámara'),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: AppColors.primary,
                    side:    const BorderSide(color: AppColors.primary),
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    shape:   RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12)),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: () => _pickImage(ref, ImageSource.gallery),
                  icon:      const Icon(Icons.photo_library_outlined),
                  label:     const Text('Galería'),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: AppColors.textSecondary,
                    side:    const BorderSide(color: AppColors.border),
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    shape:   RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12)),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 32),
          ElevatedButton(
            onPressed: (hasImage && !isLoading) ? onSave : null,
            child: isLoading
                ? const SizedBox(width: 22, height: 22,
                    child: CircularProgressIndicator(strokeWidth: 2.5,
                        color: Colors.white))
                : const Text('Guardar visita offline'),
          ),
        ],
      ),
    );
  }
}
