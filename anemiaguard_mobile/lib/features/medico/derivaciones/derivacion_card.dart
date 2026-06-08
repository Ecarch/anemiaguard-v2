import 'package:flutter/material.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/utils/date_formatter.dart';
import '../models/derivacion_model.dart';

class DerivacionCard extends StatelessWidget {
  final DerivacionModel derivacion;
  final VoidCallback?   onAtender;

  const DerivacionCard({super.key, required this.derivacion, this.onAtender});

  @override
  Widget build(BuildContext context) {
    final isPendiente = derivacion.isPendiente;
    final statusColor = isPendiente ? AppColors.riskModerate : AppColors.riskLow;
    final statusBg    = isPendiente ? AppColors.riskModerateBg : AppColors.riskLowBg;

    return Container(
      margin:  const EdgeInsets.only(bottom: 10),
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color:        AppColors.surfaceCard,
        borderRadius: BorderRadius.circular(14),
        border:       Border.all(color: AppColors.border),
        boxShadow: [
          BoxShadow(
            color:      Colors.black.withValues(alpha: 0.03),
            blurRadius: 6,
            offset:     const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              CircleAvatar(
                radius:          20,
                backgroundColor: AppColors.clinicalLight,
                child: Text(
                  derivacion.ninoNombre.isNotEmpty
                      ? derivacion.ninoNombre[0].toUpperCase()
                      : '?',
                  style: const TextStyle(
                    fontSize:   14,
                    fontWeight: FontWeight.w800,
                    color:      AppColors.clinical,
                  ),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      derivacion.ninoNombre.isNotEmpty
                          ? derivacion.ninoNombre
                          : 'Niño ID: ${derivacion.ninoId}',
                      style: const TextStyle(
                        fontSize:   14,
                        fontWeight: FontWeight.w700,
                        color:      AppColors.textPrimary,
                      ),
                    ),
                    if (derivacion.fechaDerivacion != null)
                      Text(
                        DateFormatter.fromString(derivacion.fechaDerivacion) ?? derivacion.fechaDerivacion!,
                        style: const TextStyle(
                            fontSize: 11, color: AppColors.textSecondary),
                      ),
                  ],
                ),
              ),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color:        statusBg,
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: statusColor.withValues(alpha: 0.3)),
                ),
                child: Text(
                  derivacion.status,
                  style: TextStyle(
                    fontSize:   10,
                    fontWeight: FontWeight.w700,
                    color:      statusColor,
                  ),
                ),
              ),
            ],
          ),
          if (derivacion.centroSalud != null) ...[
            const SizedBox(height: 10),
            Row(
              children: [
                const Icon(Icons.local_hospital_outlined,
                    size: 13, color: AppColors.textMuted),
                const SizedBox(width: 4),
                Text(
                  derivacion.centroSalud!,
                  style: const TextStyle(
                      fontSize: 12, color: AppColors.textSecondary),
                ),
              ],
            ),
          ],
          if (isPendiente && onAtender != null) ...[
            const SizedBox(height: 12),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton.icon(
                onPressed: onAtender,
                icon:  const Icon(Icons.check_circle_outline, size: 16),
                label: const Text('Atender derivación'),
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppColors.clinical,
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.symmetric(vertical: 10),
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10)),
                  textStyle: const TextStyle(
                      fontSize: 13, fontWeight: FontWeight.w600),
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}
