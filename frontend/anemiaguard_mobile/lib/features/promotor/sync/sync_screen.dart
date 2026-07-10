import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/connectivity_service.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/utils/date_formatter.dart';
import '../ninos/ninos_notifier.dart';
import 'sync_notifier.dart';

class SyncScreen extends ConsumerWidget {
  const SyncScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(syncProvider);
    final isOnline = ref.watch(isOnlineProvider);

    ref.listen<SyncState>(syncProvider, (_, next) {
      if (next.syncResult is AsyncData && next.pendingVisits.isEmpty) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content:         Text('¡Sincronización completa!'),
            backgroundColor: AppColors.riskLow,
          ),
        );
      } else if (next.syncResult is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content:         Text(
                (next.syncResult! as AsyncError).error.toString()),
            backgroundColor: AppColors.riskHigh,
          ),
        );
      }
    });

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Sincronización'),
        backgroundColor: AppColors.surfaceCard,
        actions: [
          IconButton(
            icon:      const Icon(Icons.refresh),
            onPressed: () => ref.read(syncProvider.notifier).refresh(),
          ),
        ],
      ),
      body: state.isLoading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: () => ref.read(syncProvider.notifier).refresh(),
              child: ListView(
                padding: const EdgeInsets.all(20),
                children: [
                  _ConnectivityChip(isOnline: isOnline),
                  const SizedBox(height: 20),
                  _SummaryCard(count: state.pendingVisits.length),
                  const SizedBox(height: 20),
                  if (state.pendingVisits.isNotEmpty) ...[
                    const Text(
                      'Pendientes de subir',
                      style: TextStyle(
                        fontSize:   13,
                        fontWeight: FontWeight.w700,
                        color:      AppColors.textSecondary,
                        letterSpacing: 0.3,
                      ),
                    ),
                    const SizedBox(height: 10),
                    ...state.pendingVisits.map(
                        (v) => _PendingVisitRow(key: ValueKey(v.id), visit: v)),
                    const SizedBox(height: 20),
                  ],
                  ElevatedButton.icon(
                    onPressed: isOnline &&
                            state.pendingVisits.isNotEmpty &&
                            state.syncResult is! AsyncLoading
                        ? () => ref.read(syncProvider.notifier).sync()
                        : null,
                    icon: state.syncResult is AsyncLoading
                        ? const SizedBox(
                            width:  18, height: 18,
                            child: CircularProgressIndicator(
                                strokeWidth: 2, color: Colors.white))
                        : const Icon(Icons.cloud_upload_outlined),
                    label: Text(
                      state.syncResult is AsyncLoading
                          ? 'Sincronizando…'
                          : 'Sincronizar ahora',
                    ),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: AppColors.clinical,
                      foregroundColor: Colors.white,
                      minimumSize: const Size.fromHeight(48),
                      shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14)),
                    ),
                  ),
                  if (!isOnline) ...[
                    const SizedBox(height: 12),
                    const Center(
                      child: Text(
                        'Conecta a internet para sincronizar',
                        style: TextStyle(fontSize: 12, color: AppColors.textMuted),
                      ),
                    ),
                  ],
                ],
              ),
            ),
    );
  }
}

class _ConnectivityChip extends StatelessWidget {
  final bool isOnline;
  const _ConnectivityChip({required this.isOnline});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding:    const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
      decoration: BoxDecoration(
        color:        isOnline ? AppColors.riskLowBg : AppColors.riskHighBg,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(
            color: isOnline ? AppColors.riskLow : AppColors.riskHigh),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(isOnline ? Icons.wifi : Icons.wifi_off,
              color: isOnline ? AppColors.riskLow : AppColors.riskHigh,
              size: 16),
          const SizedBox(width: 8),
          Text(
            isOnline ? 'Conectado a internet' : 'Sin conexión',
            style: TextStyle(
              fontSize:   13,
              fontWeight: FontWeight.w600,
              color: isOnline ? AppColors.riskLow : AppColors.riskHigh,
            ),
          ),
        ],
      ),
    );
  }
}

class _SummaryCard extends StatelessWidget {
  final int count;
  const _SummaryCard({required this.count});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding:    const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: count > 0 ? AppColors.riskModerateBg : AppColors.riskLowBg,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(
          color: count > 0
              ? AppColors.riskModerate.withValues(alpha: 0.4)
              : AppColors.riskLow.withValues(alpha: 0.4),
        ),
      ),
      child: Row(
        children: [
          Icon(
            count > 0 ? Icons.pending_actions : Icons.check_circle_outline,
            color: count > 0 ? AppColors.riskModerate : AppColors.riskLow,
            size: 32,
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  count > 0
                      ? '$count ${count == 1 ? "visita pendiente" : "visitas pendientes"}'
                      : 'Todo sincronizado',
                  style: TextStyle(
                    fontSize:   15,
                    fontWeight: FontWeight.w700,
                    color: count > 0 ? AppColors.riskModerate : AppColors.riskLow,
                  ),
                ),
                Text(
                  count > 0
                      ? 'Requieren conexión para subirse'
                      : 'No hay datos pendientes',
                  style: const TextStyle(fontSize: 12,
                      color: AppColors.textSecondary),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _PendingVisitRow extends ConsumerWidget {
  final LocalVisit visit;
  const _PendingVisitRow({super.key, required this.visit});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    // Buscar el nombre del niño por ID en la lista cargada
    final ninos   = ref.watch(ninosProvider).filtered;
    final nino    = ninos.where((n) => n.id == visit.ninoId).firstOrNull;
    final nombre  = nino?.nombreCompleto ?? visit.ninoId.substring(0, 8);

    return Container(
      margin:  const EdgeInsets.only(bottom: 8),
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color:        AppColors.surfaceCard,
        borderRadius: BorderRadius.circular(12),
        border:       Border.all(color: AppColors.border),
      ),
      child: Row(
        children: [
          const Icon(Icons.sync_outlined,
              color: AppColors.riskModerate, size: 18),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  nombre,
                  style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                      color: AppColors.textPrimary),
                ),
                Text(
                  DateFormatter.short(visit.createdAt),
                  style: const TextStyle(fontSize: 11,
                      color: AppColors.textSecondary),
                ),
              ],
            ),
          ),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
            decoration: BoxDecoration(
              color:        AppColors.riskModerateBg,
              borderRadius: BorderRadius.circular(6),
            ),
            child: const Text('PENDIENTE',
                style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700,
                    color: AppColors.riskModerate)),
          ),
        ],
      ),
    );
  }
}
