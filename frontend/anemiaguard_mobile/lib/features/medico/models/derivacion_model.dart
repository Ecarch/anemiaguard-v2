// lib/features/medico/models/derivacion_model.dart
class DerivacionModel {
  final String  id;
  final String  ninoId;
  final String  ninoNombre;
  final String  status;          // 'PENDIENTE' | 'ATENDIDA'
  final String? centroSalud;
  final String? fechaDerivacion;

  const DerivacionModel({
    required this.id,
    required this.ninoId,
    required this.ninoNombre,
    required this.status,
    this.centroSalud,
    this.fechaDerivacion,
  });

  factory DerivacionModel.fromJson(Map<String, dynamic> json) => DerivacionModel(
    id:              json['id']              as String,
    ninoId:          (json['ninoId']         as String?) ?? '',
    ninoNombre:      (json['ninoNombre']     as String?) ??
                     (json['nino']           as String?) ?? '',
    status:          (json['status']         as String?) ?? 'PENDIENTE',
    centroSalud:     json['centroSalud']     as String?,
    fechaDerivacion: json['fechaDerivacion'] as String?,
  );

  bool get isPendiente => status == 'PENDIENTE';
}
