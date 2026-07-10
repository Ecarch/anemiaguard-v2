class NinoModel {
  final String  id;
  final String  nombres;
  final String  apellidos;
  final String? fechaNacimiento;
  final String? zona;

  const NinoModel({
    required this.id,
    required this.nombres,
    required this.apellidos,
    this.fechaNacimiento,
    this.zona,
  });

  factory NinoModel.fromJson(Map<String, dynamic> json) => NinoModel(
    id:              json['id']              as String,
    nombres:         (json['nombres']        as String?) ??
                     (json['firstName']      as String?) ?? '',
    apellidos:       (json['apellidos']      as String?) ??
                     (json['lastName']       as String?) ?? '',
    fechaNacimiento: json['fechaNacimiento'] as String?,
    zona:            json['zona']            as String?,
  );

  String get nombreCompleto => '$nombres $apellidos'.trim();

  int? get edadMeses {
    if (fechaNacimiento == null) return null;
    try {
      final dob = DateTime.parse(fechaNacimiento!);
      final now = DateTime.now();
      return (now.year - dob.year) * 12 + now.month - dob.month;
    } catch (_) {
      return null;
    }
  }

  String get edadLabel {
    final m = edadMeses;
    if (m == null) return 'Edad desconocida';
    if (m < 12)   return '$m meses';
    final y = m ~/ 12;
    return '$y ${y == 1 ? "año" : "años"}';
  }
}
