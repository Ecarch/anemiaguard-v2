import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/theme/app_colors.dart';
import 'nino_card.dart';
import 'ninos_notifier.dart';

class NinosScreen extends ConsumerWidget {
  const NinosScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(ninosProvider);

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Niños registrados'),
        backgroundColor: AppColors.surfaceCard,
        actions: [
          IconButton(
            icon:      const Icon(Icons.refresh),
            onPressed: () => ref.read(ninosProvider.notifier).refresh(),
          ),
        ],
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
            child: TextField(
              onChanged: ref.read(ninosProvider.notifier).search,
              decoration: InputDecoration(
                hintText:   'Buscar por nombre o zona…',
                prefixIcon: const Icon(Icons.search, color: AppColors.textMuted),
                filled:     true,
                fillColor:  AppColors.surfaceCard,
                border:     OutlineInputBorder(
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
          ),
          if (!state.isLoading && state.error == null)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 4),
              child: Row(
                children: [
                  Text(
                    '${state.filtered.length} de ${state.all.length} niños',
                    style: const TextStyle(fontSize: 12, color: AppColors.textMuted),
                  ),
                ],
              ),
            ),
          Expanded(child: _Body(state: state)),
        ],
      ),
    );
  }
}

class _Body extends StatelessWidget {
  final NinosState state;
  const _Body({required this.state});

  @override
  Widget build(BuildContext context) {
    if (state.isLoading) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.error != null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(28),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.wifi_off, size: 48, color: AppColors.textMuted),
              const SizedBox(height: 12),
              Text(state.error!,
                  textAlign: TextAlign.center,
                  style: const TextStyle(color: AppColors.textSecondary)),
            ],
          ),
        ),
      );
    }
    if (state.filtered.isEmpty) {
      return const Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.child_care, size: 48, color: AppColors.textMuted),
            SizedBox(height: 12),
            Text('No se encontraron niños',
                style: TextStyle(color: AppColors.textSecondary)),
          ],
        ),
      );
    }
    return ListView.builder(
      padding:     const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      itemCount:   state.filtered.length,
      itemBuilder: (_, i) => NinoCard(nino: state.filtered[i]),
    );
  }
}
