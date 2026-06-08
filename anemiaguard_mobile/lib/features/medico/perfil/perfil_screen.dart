import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/auth/auth_provider.dart';
import '../../../core/theme/app_colors.dart';

class PerfilScreen extends ConsumerWidget {
  const PerfilScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth   = ref.watch(authProvider);
    final userId = auth.userId ?? 'Usuario';
    final role   = auth.role   ?? 'MÉDICO';

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Perfil'),
        backgroundColor: AppColors.surfaceCard,
      ),
      body: ListView(
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 24),
        children: [
          Center(
            child: Column(
              children: [
                CircleAvatar(
                  radius:          40,
                  backgroundColor: AppColors.clinicalLight,
                  child: Text(
                    userId.isNotEmpty ? userId[0].toUpperCase() : 'M',
                    style: const TextStyle(
                      fontSize:   28,
                      fontWeight: FontWeight.w800,
                      color:      AppColors.clinical,
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Text(
                  userId,
                  style: const TextStyle(
                    fontSize:   18,
                    fontWeight: FontWeight.w700,
                    color:      AppColors.textPrimary,
                  ),
                ),
                const SizedBox(height: 6),
                Container(
                  padding: const EdgeInsets.symmetric(
                      horizontal: 12, vertical: 4),
                  decoration: BoxDecoration(
                    color:        AppColors.clinicalLight,
                    borderRadius: BorderRadius.circular(8),
                    border: Border.all(
                        color: AppColors.clinical.withValues(alpha: 0.3)),
                  ),
                  child: Text(
                    role,
                    style: const TextStyle(
                      fontSize:   12,
                      fontWeight: FontWeight.w700,
                      color:      AppColors.clinical,
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 40),
          const Divider(color: AppColors.border),
          const SizedBox(height: 8),
          ListTile(
            leading:  const Icon(Icons.logout, color: AppColors.riskHigh),
            title: const Text(
              'Cerrar sesión',
              style: TextStyle(
                fontSize:   15,
                fontWeight: FontWeight.w600,
                color:      AppColors.riskHigh,
              ),
            ),
            onTap: () async {
              await ref.read(authProvider.notifier).logout();
            },
            shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(12)),
            tileColor:      AppColors.riskHighBg,
            contentPadding: const EdgeInsets.symmetric(
                horizontal: 16, vertical: 4),
          ),
          const SizedBox(height: 8),
          const Center(
            child: Text(
              'AnemiaguardV2 · v0.3.0',
              style: TextStyle(fontSize: 11, color: AppColors.textMuted),
            ),
          ),
        ],
      ),
    );
  }
}
