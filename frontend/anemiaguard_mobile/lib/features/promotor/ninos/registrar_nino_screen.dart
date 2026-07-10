import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/network/api_client.dart';
import '../../../core/theme/app_colors.dart';

final _registrarNinoProvider =
    StateNotifierProvider.autoDispose<_RegistrarNotifier, AsyncValue<void>>(
  (ref) => _RegistrarNotifier(ref.read(apiClientProvider)),
);

class _RegistrarNotifier extends StateNotifier<AsyncValue<void>> {
  final ApiClient _api;
  _RegistrarNotifier(this._api) : super(const AsyncData(null));

  Future<bool> registrar(Map<String, dynamic> payload) async {
    state = const AsyncLoading();
    try {
      await _api.createNino(payload);
      state = const AsyncData(null);
      return true;
    } catch (e, st) {
      state = AsyncError(_msg(e), st);
      return false;
    }
  }

  String _msg(Object e) {
    final s = e.toString().toLowerCase();
    if (s.contains('409') || s.contains('already')) return 'El niño ya existe en el sistema.';
    if (s.contains('connection') || s.contains('socket')) return 'Sin conexión. Verifica tu red.';
    return 'No se pudo registrar. Intenta de nuevo.';
  }
}

class RegistrarNinoScreen extends ConsumerStatefulWidget {
  const RegistrarNinoScreen({super.key});

  @override
  ConsumerState<RegistrarNinoScreen> createState() => _RegistrarNinoScreenState();
}

class _RegistrarNinoScreenState extends ConsumerState<RegistrarNinoScreen> {
  final _formKey        = GlobalKey<FormState>();
  final _firstNameCtrl  = TextEditingController();
  final _lastNameCtrl   = TextEditingController();
  final _districtCtrl   = TextEditingController();
  final _zoneCtrl       = TextEditingController();
  final _guardianCtrl   = TextEditingController();
  final _guardianPhone  = TextEditingController();

  DateTime? _birthDate;
  String    _sex          = '';
  bool      _consentGiven = false;

  static final _nameFmt    = FilteringTextInputFormatter.allow(
      RegExp(r'[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ\s]'));
  static final _phoneFmt   = FilteringTextInputFormatter.allow(
      RegExp(r'[0-9+\-\s]'));
  static final _addressFmt = FilteringTextInputFormatter.allow(
      RegExp(r'[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ0-9\s\-./]'));

  // Regex validators
  static final _nameRx    = RegExp(r'^[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ\s]{2,80}$');
  static final _phoneRx   = RegExp(r'^\+?[0-9\s\-]{7,15}$');
  static final _addressRx = RegExp(r'^[a-zA-ZáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙüÜñÑ0-9\s\-./]{2,80}$');

  @override
  void dispose() {
    _firstNameCtrl.dispose();
    _lastNameCtrl.dispose();
    _districtCtrl.dispose();
    _zoneCtrl.dispose();
    _guardianCtrl.dispose();
    _guardianPhone.dispose();
    super.dispose();
  }

  Future<void> _pickDate() async {
    final now    = DateTime.now();
    final picked = await showDatePicker(
      context:      context,
      initialDate:  _birthDate ?? DateTime(now.year - 1, now.month, now.day),
      firstDate:    DateTime(now.year - 6),
      lastDate:     now,
      helpText:     'Fecha de nacimiento',
    );
    if (picked != null) setState(() => _birthDate = picked);
  }

  Future<void> _submit() async {
    if (!(_formKey.currentState?.validate() ?? false)) return;
    if (_sex.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Selecciona el sexo del niño')));
      return;
    }
    if (_birthDate == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Selecciona la fecha de nacimiento')));
      return;
    }
    if (!_consentGiven) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Se requiere el consentimiento del tutor')));
      return;
    }

    final payload = <String, dynamic>{
      'firstName':    _firstNameCtrl.text.trim(),
      'lastName':     _lastNameCtrl.text.trim(),
      'birthDate':    '${_birthDate!.year.toString().padLeft(4, '0')}-'
                      '${_birthDate!.month.toString().padLeft(2, '0')}-'
                      '${_birthDate!.day.toString().padLeft(2, '0')}',
      'sex':          _sex,
      'consentGiven': _consentGiven,
      'guardian': {
        'fullName': _guardianCtrl.text.trim(),
        if (_guardianPhone.text.trim().isNotEmpty)
          'phone': _guardianPhone.text.trim(),
      },
      if (_districtCtrl.text.trim().isNotEmpty)
        'district': _districtCtrl.text.trim(),
      if (_zoneCtrl.text.trim().isNotEmpty)
        'zone': _zoneCtrl.text.trim(),
    };

    final ok = await ref.read(_registrarNinoProvider.notifier).registrar(payload);
    if (ok && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Niño registrado exitosamente'),
          backgroundColor: AppColors.riskLow,
        ),
      );
      context.pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    final state   = ref.watch(_registrarNinoProvider);
    final loading = state is AsyncLoading;
    final error   = state is AsyncError ? state.error.toString() : null;

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title: const Text('Registrar niño'),
        leading: BackButton(onPressed: () => context.pop()),
      ),
      body: SafeArea(
        child: Form(
          key: _formKey,
          child: ListView(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
            children: [
              if (error != null) ...[
                Container(
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color:        AppColors.riskHighBg,
                    borderRadius: BorderRadius.circular(10),
                    border:       Border.all(color: AppColors.riskHigh.withValues(alpha: 0.3)),
                  ),
                  child: Text(error,
                      style: const TextStyle(
                          color: AppColors.riskHigh, fontSize: 13)),
                ),
                const SizedBox(height: 12),
              ],

              _SectionHeader(label: 'Datos del niño'),
              const SizedBox(height: 10),

              _buildField(
                controller:      _firstNameCtrl,
                label:           'Nombres',
                inputFormatters: [_nameFmt],
                validator: (v) {
                  final t = v?.trim() ?? '';
                  if (t.isEmpty) return 'Requerido';
                  if (!_nameRx.hasMatch(t)) return 'Solo letras y espacios (mín. 2 caracteres)';
                  return null;
                },
              ),
              const SizedBox(height: 10),
              _buildField(
                controller:      _lastNameCtrl,
                label:           'Apellidos',
                inputFormatters: [_nameFmt],
                validator: (v) {
                  final t = v?.trim() ?? '';
                  if (t.isEmpty) return 'Requerido';
                  if (!_nameRx.hasMatch(t)) return 'Solo letras y espacios (mín. 2 caracteres)';
                  return null;
                },
              ),
              const SizedBox(height: 10),

              // Fecha de nacimiento
              GestureDetector(
                onTap: _pickDate,
                child: AbsorbPointer(
                  child: TextFormField(
                    decoration: _inputDec('Fecha de nacimiento'),
                    controller: TextEditingController(
                      text: _birthDate == null
                          ? ''
                          : '${_birthDate!.day.toString().padLeft(2,'0')}/'
                            '${_birthDate!.month.toString().padLeft(2,'0')}/'
                            '${_birthDate!.year}',
                    ),
                    validator: (_) => _birthDate == null ? 'Selecciona la fecha' : null,
                  ),
                ),
              ),
              const SizedBox(height: 10),

              // Sexo toggle
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text('Sexo',
                      style: TextStyle(
                          fontSize:   13,
                          fontWeight: FontWeight.w600,
                          color:      AppColors.textSecondary)),
                  const SizedBox(height: 6),
                  Row(
                    children: [
                      _SexButton(
                        label:    'Masculino',
                        value:    'M',
                        selected: _sex == 'M',
                        onTap:    () => setState(() => _sex = 'M'),
                      ),
                      const SizedBox(width: 10),
                      _SexButton(
                        label:    'Femenino',
                        value:    'F',
                        selected: _sex == 'F',
                        onTap:    () => setState(() => _sex = 'F'),
                      ),
                    ],
                  ),
                ],
              ),
              const SizedBox(height: 10),

              _buildField(
                controller:      _districtCtrl,
                label:           'Distrito (opcional)',
                inputFormatters: [_addressFmt],
                validator: (v) {
                  final t = v?.trim() ?? '';
                  if (t.isEmpty) return null;
                  if (!_addressRx.hasMatch(t)) return 'Mín. 2 caracteres, sin símbolos especiales';
                  return null;
                },
              ),
              const SizedBox(height: 10),
              _buildField(
                controller:      _zoneCtrl,
                label:           'Zona / Comunidad (opcional)',
                inputFormatters: [_addressFmt],
                validator: (v) {
                  final t = v?.trim() ?? '';
                  if (t.isEmpty) return null;
                  if (!_addressRx.hasMatch(t)) return 'Mín. 2 caracteres, sin símbolos especiales';
                  return null;
                },
              ),

              const SizedBox(height: 20),
              _SectionHeader(label: 'Datos del tutor'),
              const SizedBox(height: 10),

              _buildField(
                controller:      _guardianCtrl,
                label:           'Nombre completo del tutor',
                inputFormatters: [_nameFmt],
                validator: (v) {
                  final t = v?.trim() ?? '';
                  if (t.isEmpty) return 'Requerido';
                  if (!_nameRx.hasMatch(t)) return 'Solo letras y espacios (mín. 2 caracteres)';
                  return null;
                },
              ),
              const SizedBox(height: 10),
              _buildField(
                controller:      _guardianPhone,
                label:           'Teléfono del tutor (opcional)',
                keyboardType:    TextInputType.phone,
                inputFormatters: [_phoneFmt, LengthLimitingTextInputFormatter(15)],
                validator: (v) {
                  final t = v?.trim() ?? '';
                  if (t.isEmpty) return null;
                  if (!_phoneRx.hasMatch(t)) return 'Formato inválido. Ej: +51 987 654 321';
                  final digits = t.replaceAll(RegExp(r'[\s\-+]'), '');
                  if (digits.length < 7) return 'Mínimo 7 dígitos';
                  if (digits.length > 15) return 'Máximo 15 dígitos';
                  return null;
                },
              ),

              const SizedBox(height: 20),
              _SectionHeader(label: 'Consentimiento'),
              const SizedBox(height: 6),

              CheckboxListTile(
                value:          _consentGiven,
                onChanged:      (v) => setState(() => _consentGiven = v ?? false),
                title:          const Text(
                  'El tutor ha dado consentimiento para la participación del niño en el programa.',
                  style: TextStyle(fontSize: 13, color: AppColors.textSecondary),
                ),
                activeColor:    AppColors.primary,
                controlAffinity: ListTileControlAffinity.leading,
                contentPadding: EdgeInsets.zero,
              ),

              const SizedBox(height: 24),
              SizedBox(
                width:  double.infinity,
                height: 48,
                child: ElevatedButton(
                  onPressed: loading ? null : _submit,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: AppColors.primary,
                    foregroundColor: Colors.white,
                    shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12)),
                  ),
                  child: loading
                      ? const SizedBox(
                          width: 20, height: 20,
                          child: CircularProgressIndicator(
                              strokeWidth: 2, color: Colors.white))
                      : const Text('Registrar niño',
                          style: TextStyle(
                              fontSize: 15, fontWeight: FontWeight.w700)),
                ),
              ),
              const SizedBox(height: 24),
            ],
          ),
        ),
      ),
    );
  }

  InputDecoration _inputDec(String label) => InputDecoration(
        labelText:     label,
        labelStyle:    const TextStyle(fontSize: 13, color: AppColors.textSecondary),
        filled:        true,
        fillColor:     Colors.white,
        border:        OutlineInputBorder(
            borderRadius: BorderRadius.circular(10),
            borderSide:   const BorderSide(color: AppColors.border)),
        enabledBorder: OutlineInputBorder(
            borderRadius: BorderRadius.circular(10),
            borderSide:   const BorderSide(color: AppColors.border)),
        focusedBorder: OutlineInputBorder(
            borderRadius: BorderRadius.circular(10),
            borderSide:   const BorderSide(color: AppColors.primary, width: 1.5)),
        contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      );

  Widget _buildField({
    required TextEditingController   controller,
    required String                  label,
    String? Function(String?)?       validator,
    TextInputType?                   keyboardType,
    List<TextInputFormatter>?        inputFormatters,
  }) =>
      TextFormField(
        controller:      controller,
        decoration:      _inputDec(label),
        validator:       validator,
        keyboardType:    keyboardType,
        inputFormatters: inputFormatters,
        style: const TextStyle(fontSize: 14, color: AppColors.textPrimary),
        autovalidateMode: AutovalidateMode.onUserInteraction,
      );
}

class _SectionHeader extends StatelessWidget {
  final String label;
  const _SectionHeader({required this.label});

  @override
  Widget build(BuildContext context) => Text(
        label.toUpperCase(),
        style: const TextStyle(
          fontSize:      11,
          fontWeight:    FontWeight.w700,
          color:         AppColors.textMuted,
          letterSpacing: 0.8,
        ),
      );
}

class _SexButton extends StatelessWidget {
  final String label;
  final String value;
  final bool   selected;
  final VoidCallback onTap;

  const _SexButton({
    required this.label,
    required this.value,
    required this.selected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: GestureDetector(
        onTap: onTap,
        child: Container(
          padding: const EdgeInsets.symmetric(vertical: 12),
          decoration: BoxDecoration(
            color:        selected ? AppColors.primary : Colors.white,
            borderRadius: BorderRadius.circular(10),
            border:       Border.all(
                color: selected ? AppColors.primary : AppColors.border,
                width: selected ? 1.5 : 1),
          ),
          child: Text(
            label,
            textAlign: TextAlign.center,
            style: TextStyle(
              fontSize:   13,
              fontWeight: FontWeight.w600,
              color:      selected ? Colors.white : AppColors.textSecondary,
            ),
          ),
        ),
      ),
    );
  }
}
