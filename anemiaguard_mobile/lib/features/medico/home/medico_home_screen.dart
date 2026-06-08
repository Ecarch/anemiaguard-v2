import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/auth/auth_provider.dart';
import '../../../core/theme/app_colors.dart';
import 'medico_home_notifier.dart';

class MedicoHomeScreen extends ConsumerWidget {
  const MedicoHomeScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state    = ref.watch(medicoHomeProvider);
    final userName = ref.watch(authProvider).userId ?? 'Médico';

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () => ref.read(medicoHomeProvider.notifier).refresh(),
          child: ListView(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
            children: [
              _GreetingCard(userName: userName),
              const SizedBox(height: 20),
              if (state.isLoading)
                const Center(
                  child: Padding(
                    padding: EdgeInsets.all(16),
                    child: CircularProgressIndicator(),
                  ),
                )
              else
                _StatCard(
                  icon:  Icons.assignment_outlined,
                  color: state.pendingCount > 0
                      ? AppColors.riskModerate
                      : AppColors.riskLow,
                  bg: state.pendingCount > 0
                      ? AppColors.riskModerateBg
                      : AppColors.riskLowBg,
                  label: 'Derivaciones pendientes',
                  value: '${state.pendingCount}',
                ),
              const SizedBox(height: 24),
              const Text(
                'Acciones rápidas',
                style: TextStyle(
                  fontSize:      13,
                  fontWeight:    FontWeight.w700,
                  color:         AppColors.textSecondary,
                  letterSpacing: 0.4,
                ),
              ),
              const SizedBox(height: 12),
              _ActionCard(
                icon:     Icons.medical_services_outlined,
                title:    'Ver derivaciones',
                subtitle: 'Revisar y atender derivaciones',
                color:    AppColors.clinical,
                onTap:    () => context.go('/medico/derivaciones'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _GreetingCard extends StatelessWidget {
  final String userName;
  const _GreetingCard({required this.userName});

  @override
  Widget build(BuildContext context) {
    final hour     = DateTime.now().hour;
    final greeting = hour < 12
        ? 'Buenos días'
        : hour < 18
            ? 'Buenas tardes'
            : 'Buenas noches';
    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          begin:  Alignment.topLeft,
          end:    Alignment.bottomRight,
          colors: [AppColors.clinical, AppColors.accent],
        ),
        borderRadius: BorderRadius.circular(20),
      ),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('$greeting,',
                    style: const TextStyle(
                        fontSize:   14,
                        color:      Colors.white70,
                        fontWeight: FontWeight.w500)),
                const SizedBox(height: 2),
                Text(userName,
                    style: const TextStyle(
                        fontSize:    20,
                        fontWeight:  FontWeight.w800,
                        color:       Colors.white,
                        letterSpacing: -0.3)),
                const SizedBox(height: 6),
                const Text('Sistema de derivaciones por anemia',
                    style: TextStyle(fontSize: 12, color: Colors.white60)),
              ],
            ),
          ),
          Container(
            width:  52,
            height: 52,
            decoration: BoxDecoration(
              color:        Colors.white.withValues(alpha: 0.15),
              borderRadius: BorderRadius.circular(14),
            ),
            child: const Icon(Icons.local_hospital_outlined,
                color: Colors.white, size: 26),
          ),
        ],
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  final IconData icon;
  final Color    color;
  final Color    bg;
  final String   label;
  final String   value;

  const _StatCard({
    required this.icon,
    required this.color,
    required this.bg,
    required this.label,
    required this.value,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
      decoration: BoxDecoration(
        color:        bg,
        borderRadius: BorderRadius.circular(16),
        border:       Border.all(color: color.withValues(alpha: 0.25)),
      ),
      child: Row(
        children: [
          Container(
            width:  40,
            height: 40,
            decoration: BoxDecoration(
              color:        color.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Icon(icon, color: color, size: 20),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Text(label,
                style: TextStyle(
                    fontSize:   13,
                    color:      color,
                    fontWeight: FontWeight.w600)),
          ),
          Text(value,
              style: TextStyle(
                  fontSize:   28,
                  fontWeight: FontWeight.w800,
                  color:      color)),
        ],
      ),
    );
  }
}

class _ActionCard extends StatelessWidget {
  final IconData     icon;
  final String       title;
  final String       subtitle;
  final Color        color;
  final VoidCallback onTap;

  const _ActionCard({
    required this.icon,
    required this.title,
    required this.subtitle,
    required this.color,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        decoration: BoxDecoration(
          color:        AppColors.surfaceCard,
          borderRadius: BorderRadius.circular(14),
          border:       Border.all(color: AppColors.border),
          boxShadow: [
            BoxShadow(
              color:      Colors.black.withValues(alpha: 0.04),
              blurRadius: 8,
              offset:     const Offset(0, 2),
            ),
          ],
        ),
        child: Row(
          children: [
            Container(
              width:  42,
              height: 42,
              decoration: BoxDecoration(
                color:        color.withValues(alpha: 0.10),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(icon, color: color, size: 20),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title,
                      style: const TextStyle(
                          fontSize:   14,
                          fontWeight: FontWeight.w700,
                          color:      AppColors.textPrimary)),
                  const SizedBox(height: 2),
                  Text(subtitle,
                      style: const TextStyle(
                          fontSize: 12, color: AppColors.textSecondary)),
                ],
              ),
            ),
            const Icon(Icons.chevron_right,
                color: AppColors.textMuted, size: 18),
          ],
        ),
      ),
    );
  }
}
