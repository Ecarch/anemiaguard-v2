import 'dart:io';
import 'package:dio/dio.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:image_picker/image_picker.dart';
import 'package:path_provider/path_provider.dart';
import '../../../core/theme/app_colors.dart';
import '../models/nino_model.dart';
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
                      await ref.read(nuevaVisitaProvider.notifier).guardarYSubir();
                    },
                    onHome: () {
                      ref.read(nuevaVisitaProvider.notifier).reset();
                      setState(() => _step = 0);
                      context.go('/home');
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

class _Step2Datos extends ConsumerStatefulWidget {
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
  ConsumerState<_Step2Datos> createState() => _Step2DatosState();
}

class _Step2DatosState extends ConsumerState<_Step2Datos> {
  final _formKey = GlobalKey<FormState>();

  static final _decimalFmt = FilteringTextInputFormatter.allow(
      RegExp(r'[0-9.]'));
  static final _decimalRx = RegExp(r'^\d+(\.\d{1,3})?$');

  String? _validatePeso(String? v) {
    final t = v?.trim() ?? '';
    if (t.isEmpty) return null;
    if (!_decimalRx.hasMatch(t)) return 'Formato inválido. Ej: 10.5';
    final n = double.tryParse(t);
    if (n == null) return 'Número inválido';
    if (n < 0.5 || n > 30) return 'Rango válido: 0.5 – 30 kg';
    return null;
  }

  String? _validateTalla(String? v) {
    final t = v?.trim() ?? '';
    if (t.isEmpty) return null;
    if (!_decimalRx.hasMatch(t)) return 'Formato inválido. Ej: 75.0';
    final n = double.tryParse(t);
    if (n == null) return 'Número inválido';
    if (n < 30 || n > 130) return 'Rango válido: 30 – 130 cm';
    return null;
  }

  void _submit() {
    if (_formKey.currentState?.validate() ?? false) widget.onNext();
  }

  @override
  Widget build(BuildContext context) {
    final nino = ref.watch(nuevaVisitaProvider).ninoSeleccionado!;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
      child: Form(
        key: _formKey,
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
            _DataField(
              label:     'Peso (kg)',
              hint:      'Ej: 10.5',
              ctrl:      widget.pesoCtrl,
              keyboard:  const TextInputType.numberWithOptions(decimal: true),
              formatter: _decimalFmt,
              validator: _validatePeso,
            ),
            const SizedBox(height: 14),
            _DataField(
              label:     'Talla (cm)',
              hint:      'Ej: 75.0',
              ctrl:      widget.tallaCtrl,
              keyboard:  const TextInputType.numberWithOptions(decimal: true),
              formatter: _decimalFmt,
              validator: _validateTalla,
            ),
            const SizedBox(height: 32),
            ElevatedButton(onPressed: _submit, child: const Text('Continuar →')),
          ],
        ),
      ),
    );
  }
}

class _DataField extends StatelessWidget {
  final String                  label;
  final String                  hint;
  final TextEditingController   ctrl;
  final TextInputType           keyboard;
  final TextInputFormatter      formatter;
  final String? Function(String?)? validator;

  const _DataField({
    required this.label,
    required this.hint,
    required this.ctrl,
    required this.keyboard,
    required this.formatter,
    required this.validator,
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
        TextFormField(
          controller:      ctrl,
          keyboardType:    keyboard,
          inputFormatters: [formatter],
          validator:       validator,
          autovalidateMode: AutovalidateMode.onUserInteraction,
          decoration: InputDecoration(hintText: hint),
        ),
      ],
    );
  }
}

class _Step3Imagen extends ConsumerStatefulWidget {
  final NuevaVisitaState state;
  final VoidCallback     onSave;
  final VoidCallback     onHome;

  const _Step3Imagen({
    super.key,
    required this.state,
    required this.onSave,
    required this.onHome,
  });

  @override
  ConsumerState<_Step3Imagen> createState() => _Step3ImagenState();
}

class _Step3ImagenState extends ConsumerState<_Step3Imagen> {
  static final _picker   = ImagePicker();
  bool         _downloading = false;

  Future<void> _pickImage(ImageSource source) async {
    final file = await _picker.pickImage(source: source, imageQuality: 85);
    if (file != null) {
      ref.read(nuevaVisitaProvider.notifier).setImagePath(file.path);
    }
  }

  static final _urlRx = RegExp(r'^https?://[^\s]{3,}$');

  Future<void> _pickFromUrl(BuildContext context) async {
    final ctrl = TextEditingController();
    final url = await showDialog<String>(
      context: context,
      builder: (_) => StatefulBuilder(
        builder: (ctx, setStateDlg) {
          String? urlError;
          return AlertDialog(
            title: const Text('URL de imagen',
                style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
            content: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Pega la URL de una imagen JPG o PNG.',
                  style: TextStyle(fontSize: 13, color: AppColors.textSecondary),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller:  ctrl,
                  autofocus:   true,
                  keyboardType: TextInputType.url,
                  onChanged: (_) {
                    if (urlError != null) setStateDlg(() => urlError = null);
                  },
                  decoration: InputDecoration(
                    hintText:    'https://…',
                    prefixIcon:  const Icon(Icons.link),
                    errorText:   urlError,
                  ),
                ),
              ],
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(ctx),
                child: const Text('Cancelar'),
              ),
              ElevatedButton(
                onPressed: () {
                  final t = ctrl.text.trim();
                  if (t.isEmpty) {
                    setStateDlg(() => urlError = 'La URL es requerida');
                    return;
                  }
                  if (!_urlRx.hasMatch(t)) {
                    setStateDlg(() => urlError = 'URL inválida. Debe comenzar con https://');
                    return;
                  }
                  Navigator.pop(ctx, t);
                },
                child: const Text('Descargar'),
              ),
            ],
          );
        },
      ),
    );
    if (url == null || url.isEmpty) return;
    await _downloadUrl(url);
  }

  Future<void> _downloadUrl(String url) async {
    setState(() => _downloading = true);
    try {
      final dir  = await getTemporaryDirectory();
      final name = 'conjuntiva_${DateTime.now().millisecondsSinceEpoch}.jpg';
      final path = '${dir.path}/$name';
      await Dio().download(url, path);
      ref.read(nuevaVisitaProvider.notifier).setImagePath(path);
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('No se pudo descargar. Verifica la URL.'),
            backgroundColor: AppColors.riskHigh,
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _downloading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    // Resultado IA disponible — mostrar tarjeta en lugar del picker
    if (widget.state.uploadResult != null) {
      return _IaResultCard(
        result: widget.state.uploadResult!,
        onHome: widget.onHome,
      );
    }

    // Guardado offline — mostrar confirmación
    if (widget.state.offlineSaved) {
      return _OfflineSavedCard(
        state:  widget.state,
        onHome: widget.onHome,
      );
    }

    final hasImage  = widget.state.imagePath != null && widget.state.imagePath!.isNotEmpty;
    final isSaving  = widget.state.saveState is AsyncLoading;
    final isLoading = isSaving || _downloading;

    // Enviando al servidor — spinner prominente
    if (isSaving) return _AnalyzingCard(nino: widget.state.ninoSeleccionado);

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Imagen de conjuntiva',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 6),
          const Text(
            'Usa la cámara, selecciona de galería, o pega la URL de una imagen.',
            style: TextStyle(fontSize: 13, color: AppColors.textSecondary, height: 1.5),
          ),
          const SizedBox(height: 20),

          // Preview / placeholder
          GestureDetector(
            onTap: () => _pickImage(ImageSource.camera),
            child: Container(
              width:  double.infinity,
              height: 190,
              decoration: BoxDecoration(
                color:        hasImage ? AppColors.riskLowBg : AppColors.surfacePage,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(
                  color: hasImage ? AppColors.riskLow : AppColors.border,
                  width: hasImage ? 1.5 : 1,
                ),
              ),
              child: _downloading
                  ? const Center(child: CircularProgressIndicator())
                  : hasImage
                      ? ClipRRect(
                          borderRadius: BorderRadius.circular(15),
                          child: Image.file(
                            File(widget.state.imagePath!),
                            fit: BoxFit.cover,
                            width: double.infinity,
                            height: double.infinity,
                            errorBuilder: (_, __, ___) => Column(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                const Icon(Icons.check_circle,
                                    color: AppColors.riskLow, size: 40),
                                const SizedBox(height: 6),
                                const Text('Imagen seleccionada ✓',
                                    style: TextStyle(fontSize: 13,
                                        fontWeight: FontWeight.w700,
                                        color: AppColors.riskLow)),
                                const SizedBox(height: 4),
                                Text(
                                  widget.state.imagePath!.split('/').last,
                                  style: const TextStyle(fontSize: 10,
                                      color: AppColors.textSecondary),
                                  overflow: TextOverflow.ellipsis,
                                ),
                              ],
                            ),
                          ),
                        )
                      : const Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Icon(Icons.add_photo_alternate_outlined,
                                color: AppColors.textMuted, size: 44),
                            SizedBox(height: 8),
                            Text('Toca para abrir la cámara',
                                style: TextStyle(fontSize: 12,
                                    color: AppColors.textSecondary)),
                          ],
                        ),
            ),
          ),

          const SizedBox(height: 14),

          // Botones de origen
          Row(
            children: [
              _ImgBtn(
                icon:  Icons.camera_alt,
                label: 'Cámara',
                color: AppColors.primary,
                onTap: () => _pickImage(ImageSource.camera),
              ),
              const SizedBox(width: 8),
              _ImgBtn(
                icon:  Icons.photo_library_outlined,
                label: 'Galería',
                color: AppColors.clinical,
                onTap: () => _pickImage(ImageSource.gallery),
              ),
              const SizedBox(width: 8),
              _ImgBtn(
                icon:  Icons.link,
                label: 'URL',
                color: AppColors.accent,
                onTap: () => _pickFromUrl(context),
              ),
            ],
          ),

          if (hasImage) ...[
            const SizedBox(height: 10),
            GestureDetector(
              onTap: () =>
                  ref.read(nuevaVisitaProvider.notifier).setImagePath(''),
              child: const Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(Icons.refresh, size: 14, color: AppColors.textMuted),
                  SizedBox(width: 4),
                  Text('Cambiar imagen',
                      style: TextStyle(
                          fontSize: 12, color: AppColors.textMuted)),
                ],
              ),
            ),
          ],

          const SizedBox(height: 28),
          ElevatedButton(
            onPressed: (hasImage && !isLoading) ? widget.onSave : null,
            child: _downloading
                ? const SizedBox(
                    width: 22, height: 22,
                    child: CircularProgressIndicator(
                        strokeWidth: 2.5, color: Colors.white))
                : const Text('Guardar y analizar'),
          ),
        ],
      ),
    );
  }
}

class _ImgBtn extends StatelessWidget {
  final IconData     icon;
  final String       label;
  final Color        color;
  final VoidCallback onTap;
  const _ImgBtn({required this.icon, required this.label,
                 required this.color, required this.onTap});

  @override
  Widget build(BuildContext context) => Expanded(
    child: OutlinedButton(
      onPressed: onTap,
      style: OutlinedButton.styleFrom(
        foregroundColor: color,
        side:    BorderSide(color: color.withValues(alpha: 0.5)),
        padding: const EdgeInsets.symmetric(vertical: 10),
        shape:   RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(12)),
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 20),
          const SizedBox(height: 3),
          Text(label, style: const TextStyle(fontSize: 11,
              fontWeight: FontWeight.w600)),
        ],
      ),
    ),
  );
}

// ──────────────────────────────────────────────
// Tarjeta de resultado IA
// ──────────────────────────────────────────────
class _IaResultCard extends StatelessWidget {
  final UploadResult result;
  final VoidCallback onHome;

  const _IaResultCard({required this.result, required this.onHome});

  Color get _scoreColor {
    if (result.qualityScore >= 0.70) return AppColors.riskLow;
    if (result.qualityScore >= 0.50) return const Color(0xFFF59E0B);
    return AppColors.riskHigh;
  }

  String get _scoreLabel {
    if (result.qualityScore >= 0.70) return 'Buena';
    if (result.qualityScore >= 0.50) return 'Aceptable';
    return 'Baja';
  }

  @override
  Widget build(BuildContext context) {
    final pct = (result.qualityScore * 100).round();

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 28),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          // Encabezado
          const Icon(Icons.check_circle_outline_rounded,
              color: AppColors.riskLow, size: 52),
          const SizedBox(height: 10),
          const Text('Visita registrada',
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 4),
          Text('ID ${result.visitaId.substring(0, 8)}…',
              style: const TextStyle(fontSize: 11, color: AppColors.textMuted)),

          const SizedBox(height: 28),

          // Score de calidad
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color:        AppColors.surfaceCard,
              borderRadius: BorderRadius.circular(16),
              border:       Border.all(color: AppColors.border),
            ),
            child: Column(
              children: [
                const Text('Calidad de imagen',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                        color: AppColors.textSecondary)),
                const SizedBox(height: 16),
                SizedBox(
                  width: 110, height: 110,
                  child: Stack(
                    fit: StackFit.expand,
                    children: [
                      CircularProgressIndicator(
                        value:            result.qualityScore,
                        strokeWidth:      9,
                        backgroundColor:  AppColors.border,
                        color:            _scoreColor,
                      ),
                      Center(
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text('$pct%',
                                style: TextStyle(
                                    fontSize: 22, fontWeight: FontWeight.w800,
                                    color: _scoreColor)),
                            Text(_scoreLabel,
                                style: const TextStyle(fontSize: 10,
                                    color: AppColors.textMuted)),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                // Válida / No válida
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
                  decoration: BoxDecoration(
                    color:        result.imageValid
                        ? AppColors.riskLowBg
                        : AppColors.riskHighBg,
                    borderRadius: BorderRadius.circular(20),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Icon(
                        result.imageValid
                            ? Icons.check_circle
                            : Icons.cancel_rounded,
                        size:  16,
                        color: result.imageValid
                            ? AppColors.riskLow
                            : AppColors.riskHigh,
                      ),
                      const SizedBox(width: 6),
                      Text(
                        result.imageValid
                            ? 'Imagen válida para análisis'
                            : 'Imagen no apta — intenta de nuevo',
                        style: TextStyle(
                          fontSize:   12,
                          fontWeight: FontWeight.w600,
                          color: result.imageValid
                              ? AppColors.riskLow
                              : AppColors.riskHigh,
                        ),
                      ),
                    ],
                  ),
                ),
                // Razones de fallo de calidad (HU-08)
                if (!result.imageValid && result.failedReasons.isNotEmpty) ...[
                  const SizedBox(height: 12),
                  ...result.failedReasons.map((r) => _FailedReasonRow(reason: r)),
                ],
              ],
            ),
          ),

          const SizedBox(height: 16),

          // Resultado de anemia (si ya está disponible)
          if (result.hasFullResult)
            _DiagnosticoCard(result: result)
          else if (result.analisisEncolado)
            Container(
              width:   double.infinity,
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color:        AppColors.primaryLight,
                borderRadius: BorderRadius.circular(12),
              ),
              child: Row(
                children: [
                  const SizedBox(
                    width: 18, height: 18,
                    child: CircularProgressIndicator(
                      strokeWidth: 2.5,
                      color:       AppColors.primary,
                    ),
                  ),
                  const SizedBox(width: 10),
                  const Expanded(
                    child: Text(
                      'Análisis de anemia en proceso…\nEl resultado estará disponible en minutos.',
                      style: TextStyle(fontSize: 12, color: AppColors.primary,
                          height: 1.4),
                    ),
                  ),
                ],
              ),
            ),

          const SizedBox(height: 28),
          ElevatedButton.icon(
            onPressed: onHome,
            icon:  const Icon(Icons.home_rounded),
            label: const Text('Ir al inicio'),
            style: ElevatedButton.styleFrom(
              minimumSize: const Size(double.infinity, 48),
            ),
          ),
        ],
      ),
    );
  }
}

// ──────────────────────────────────────────────
// Fila de razón de fallo de calidad (HU-08)
// ──────────────────────────────────────────────
class _FailedReasonRow extends StatelessWidget {
  final String reason;
  const _FailedReasonRow({required this.reason});

  IconData get _icon {
    final r = reason.toLowerCase();
    if (r.contains('oscur') || r.contains('iluminaci')) {
      return Icons.brightness_low_rounded;
    }
    if (r.contains('borros') || r.contains('nitidez') || r.contains('blur')) {
      return Icons.blur_on_rounded;
    }
    if (r.contains('ojo') || r.contains('eye')) {
      return Icons.remove_red_eye_outlined;
    }
    return Icons.error_outline_rounded;
  }

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(top: 6),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(_icon, size: 14, color: AppColors.riskHigh),
        const SizedBox(width: 6),
        Expanded(
          child: Text(
            reason,
            style: const TextStyle(
              fontSize: 12,
              color: AppColors.riskHigh,
              height: 1.3,
            ),
          ),
        ),
      ],
    ),
  );
}

// ──────────────────────────────────────────────
// Pantalla de análisis en curso
// ──────────────────────────────────────────────
class _AnalyzingCard extends StatelessWidget {
  final NinoModel? nino;
  const _AnalyzingCard({this.nino});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const SizedBox(
              width: 72, height: 72,
              child: CircularProgressIndicator(
                strokeWidth: 5,
                color: AppColors.clinical,
              ),
            ),
            const SizedBox(height: 28),
            const Text(
              'Subiendo imagen…',
              style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700,
                  color: AppColors.textPrimary),
            ),
            const SizedBox(height: 8),
            if (nino != null)
              Text(
                nino!.nombreCompleto,
                style: const TextStyle(fontSize: 13, color: AppColors.textSecondary),
              ),
            const SizedBox(height: 20),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
              decoration: BoxDecoration(
                color:        AppColors.primaryLight,
                borderRadius: BorderRadius.circular(12),
              ),
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Icon(Icons.biotech_rounded, size: 16, color: AppColors.primary),
                  SizedBox(width: 8),
                  Text(
                    'Analizando conjuntiva con IA…',
                    style: TextStyle(fontSize: 12, color: AppColors.primary,
                        fontWeight: FontWeight.w600),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

// ──────────────────────────────────────────────
// Tarjeta de guardado offline
// ──────────────────────────────────────────────
class _OfflineSavedCard extends StatelessWidget {
  final NuevaVisitaState state;
  final VoidCallback     onHome;
  const _OfflineSavedCard({required this.state, required this.onHome});

  @override
  Widget build(BuildContext context) {
    final nino = state.ninoSeleccionado;
    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 28),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          const Icon(Icons.cloud_off_rounded,
              color: AppColors.riskModerate, size: 52),
          const SizedBox(height: 10),
          const Text('Visita guardada offline',
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 4),
          const Text('Se sincronizará automáticamente cuando tengas conexión.',
              textAlign: TextAlign.center,
              style: TextStyle(fontSize: 13, color: AppColors.textSecondary,
                  height: 1.5)),
          const SizedBox(height: 28),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(
              color:        AppColors.surfaceCard,
              borderRadius: BorderRadius.circular(16),
              border:       Border.all(color: AppColors.border),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (nino != null) ...[
                  _OfflineRow(icon: Icons.child_care,
                      label: 'Niño', value: nino.nombreCompleto),
                  const SizedBox(height: 10),
                ],
                if (state.peso != null)
                  _OfflineRow(icon: Icons.monitor_weight_outlined,
                      label: 'Peso', value: '${state.peso} kg'),
                if (state.peso != null) const SizedBox(height: 10),
                if (state.talla != null)
                  _OfflineRow(icon: Icons.straighten,
                      label: 'Talla', value: '${state.talla} cm'),
                if (state.talla != null) const SizedBox(height: 10),
                _OfflineRow(icon: Icons.image_outlined,
                    label: 'Imagen', value: 'Guardada localmente'),
              ],
            ),
          ),
          const SizedBox(height: 16),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color:        AppColors.riskModerateBg,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(
                  color: AppColors.riskModerate.withValues(alpha: 0.3)),
            ),
            child: Row(
              children: const [
                Icon(Icons.sync, color: AppColors.riskModerate, size: 18),
                SizedBox(width: 10),
                Expanded(
                  child: Text(
                    'El análisis de anemia se realizará cuando la visita se sincronice con el servidor.',
                    style: TextStyle(fontSize: 12, color: AppColors.riskModerate,
                        height: 1.4),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 28),
          ElevatedButton.icon(
            onPressed: onHome,
            icon:  const Icon(Icons.home_rounded),
            label: const Text('Ir al inicio'),
            style: ElevatedButton.styleFrom(
              minimumSize: const Size(double.infinity, 48),
            ),
          ),
        ],
      ),
    );
  }
}

class _OfflineRow extends StatelessWidget {
  final IconData icon;
  final String   label;
  final String   value;
  const _OfflineRow({required this.icon, required this.label, required this.value});

  @override
  Widget build(BuildContext context) => Row(
    children: [
      Icon(icon, size: 16, color: AppColors.textMuted),
      const SizedBox(width: 10),
      Text('$label: ', style: const TextStyle(fontSize: 13,
          color: AppColors.textSecondary)),
      Expanded(
        child: Text(value, style: const TextStyle(fontSize: 13,
            fontWeight: FontWeight.w600, color: AppColors.textPrimary),
            overflow: TextOverflow.ellipsis),
      ),
    ],
  );
}

class _DiagnosticoCard extends StatelessWidget {
  final UploadResult result;
  const _DiagnosticoCard({required this.result});

  Color get _riskColor {
    switch (result.riskLevel?.toUpperCase()) {
      case 'NORMAL':   return AppColors.riskLow;
      case 'LEVE':     return const Color(0xFF84CC16);
      case 'MODERADO': return AppColors.riskModerate;
      case 'SEVERO':   return AppColors.riskHigh;
      default:         return AppColors.textMuted;
    }
  }

  Color get _riskBg {
    switch (result.riskLevel?.toUpperCase()) {
      case 'NORMAL':   return AppColors.riskLowBg;
      case 'LEVE':     return const Color(0xFFF7FEE7);
      case 'MODERADO': return AppColors.riskModerateBg;
      case 'SEVERO':   return AppColors.riskHighBg;
      default:         return AppColors.surfacePage;
    }
  }

  String get _pallorLabel {
    switch (result.pallorLevel?.toLowerCase()) {
      case 'normal':   return 'Sin palidez';
      case 'leve':     return 'Palidez leve';
      case 'moderado': return 'Palidez moderada';
      case 'severo':   return 'Palidez severa';
      default:         return result.pallorLevel ?? '';
    }
  }

  Color _confiabilidadColor(String nivel) {
    switch (nivel.toLowerCase()) {
      case 'alta':  return AppColors.riskLow;
      case 'media': return const Color(0xFFF59E0B);
      default:      return AppColors.riskHigh;
    }
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color:        _riskBg,
        borderRadius: BorderRadius.circular(16),
        border:       Border.all(color: _riskColor.withValues(alpha: 0.4)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(Icons.biotech_rounded, color: _riskColor, size: 18),
              const SizedBox(width: 8),
              Text(
                'Resultado del análisis',
                style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700,
                    color: _riskColor),
              ),
            ],
          ),
          const SizedBox(height: 12),
          _ResultRow(label: 'Nivel de palidez', value: _pallorLabel, color: _riskColor),
          const SizedBox(height: 6),
          _ResultRow(label: 'Riesgo de anemia', value: result.riskLevel ?? '', color: _riskColor),
          // Confiabilidad IA (HU-11)
          if (result.confiabilidadNivel != null) ...[
            const SizedBox(height: 6),
            _ResultRow(
              label: 'Confiabilidad IA',
              value: result.confiabilidadNivel!,
              color: _confiabilidadColor(result.confiabilidadNivel!),
            ),
          ],
          if (result.recommendedAction != null &&
              !result.recommendedAction!.startsWith('[MOCK]')) ...[
            const SizedBox(height: 10),
            Text(
              result.recommendedAction!,
              style: TextStyle(fontSize: 12, color: _riskColor, height: 1.4),
            ),
          ],
          // Sugerir recaptura (HU-11)
          if (result.sugerirRecaptura == true) ...[
            const SizedBox(height: 12),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
              decoration: BoxDecoration(
                color:        const Color(0xFFFEF3C7),
                borderRadius: BorderRadius.circular(10),
                border: Border.all(
                    color: const Color(0xFFF59E0B).withValues(alpha: 0.5)),
              ),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: const [
                  Icon(Icons.camera_alt_outlined,
                      size: 16, color: Color(0xFFD97706)),
                  SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      'La confiabilidad del análisis es baja. Se recomienda capturar una nueva imagen para mejorar el diagnóstico.',
                      style: TextStyle(
                        fontSize: 12,
                        color:    Color(0xFFD97706),
                        height:   1.4,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _ResultRow extends StatelessWidget {
  final String label;
  final String value;
  final Color  color;
  const _ResultRow({required this.label, required this.value, required this.color});

  @override
  Widget build(BuildContext context) => Row(
    mainAxisAlignment: MainAxisAlignment.spaceBetween,
    children: [
      Text(label, style: const TextStyle(fontSize: 12, color: AppColors.textSecondary)),
      Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
        decoration: BoxDecoration(
          color:        color.withValues(alpha: 0.12),
          borderRadius: BorderRadius.circular(8),
        ),
        child: Text(
          value.toUpperCase(),
          style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: color),
        ),
      ),
    ],
  );
}
