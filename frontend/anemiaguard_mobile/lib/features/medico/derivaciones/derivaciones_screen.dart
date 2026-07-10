import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'derivacion_card.dart';
import 'derivaciones_notifier.dart';

class DerivacionesScreen extends ConsumerWidget {
  const DerivacionesScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(derivacionesProvider);

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Derivaciones'),
        backgroundColor: AppColors.surfaceCard,
        actions: [
          IconButton(
            icon:      const Icon(Icons.refresh),
            onPressed: () => ref.read(derivacionesProvider.notifier).refresh(),
          ),
        ],
      ),
      body: Column(
        children: [
          _FilterBar(
            current:  state.currentStatus,
            onFilter: ref.read(derivacionesProvider.notifier).filterByStatus,
          ),
          Expanded(child: _Body(state: state)),
        ],
      ),
    );
  }
}

class _FilterBar extends StatelessWidget {
  final String             current;
  final void Function(String) onFilter;

  const _FilterBar({required this.current, required this.onFilter});

  @override
  Widget build(BuildContext context) {
    return Container(
      color:   AppColors.surfaceCard,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
      child: Row(
        children: ['PENDIENTE', 'ATENDIDA'].map((s) {
          final isActive = current == s;
          return Expanded(
            child: GestureDetector(
              onTap: () => onFilter(s),
              child: Container(
                margin:  EdgeInsets.only(right: s == 'PENDIENTE' ? 8 : 0),
                padding: const EdgeInsets.symmetric(vertical: 10),
                decoration: BoxDecoration(
                  color: isActive ? AppColors.clinical : AppColors.surfacePage,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(
                    color: isActive ? AppColors.clinical : AppColors.border,
                  ),
                ),
                child: Center(
                  child: Text(
                    s,
                    style: TextStyle(
                      fontSize:   12,
                      fontWeight: FontWeight.w700,
                      color: isActive ? Colors.white : AppColors.textSecondary,
                    ),
                  ),
                ),
              ),
            ),
          );
        }).toList(),
      ),
    );
  }
}

class _Body extends ConsumerWidget {
  final DerivacionesState state;
  const _Body({required this.state});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    if (state.isLoading) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.error != null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.error_outline,
                  color: AppColors.riskHigh, size: 44),
              const SizedBox(height: 12),
              Text(state.error!,
                  textAlign: TextAlign.center,
                  style: const TextStyle(
                      fontSize: 13, color: AppColors.textSecondary)),
              const SizedBox(height: 16),
              ElevatedButton(
                onPressed: () =>
                    ref.read(derivacionesProvider.notifier).refresh(),
                child: const Text('Reintentar'),
              ),
            ],
          ),
        ),
      );
    }
    if (state.derivaciones.isEmpty) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.inbox_outlined,
                color: AppColors.textMuted, size: 44),
            const SizedBox(height: 12),
            Text(
              state.currentStatus == 'PENDIENTE'
                  ? 'No hay derivaciones pendientes'
                  : 'No hay derivaciones atendidas',
              style: const TextStyle(
                  fontSize: 13, color: AppColors.textSecondary),
            ),
          ],
        ),
      );
    }
    return RefreshIndicator(
      onRefresh: () => ref.read(derivacionesProvider.notifier).refresh(),
      child: ListView.builder(
        padding:     const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
        itemCount:   state.derivaciones.length,
        itemBuilder: (_, i) {
          final d = state.derivaciones[i];
          return DerivacionCard(
            key:        ValueKey(d.id),
            derivacion: d,
            onAtender:  d.isPendiente
                ? () => context.push(
                      '/medico/atender/${d.id}',
                      extra: {'ninoNombre': d.ninoNombre},
                    )
                : null,
          );
        },
      ),
    );
  }
}
