import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import '../../core/theme/app_colors.dart';

class PromotorShell extends StatelessWidget {
  final StatefulNavigationShell navigationShell;
  const PromotorShell({super.key, required this.navigationShell});

  static const _tabs = [
    _TabItem(icon: Icons.home_outlined,        activeIcon: Icons.home,         label: 'Inicio'),
    _TabItem(icon: Icons.child_care_outlined,   activeIcon: Icons.child_care,   label: 'Niños'),
    _TabItem(icon: Icons.add_circle_outline,    activeIcon: Icons.add_circle,   label: 'Visita'),
    _TabItem(icon: Icons.cloud_upload_outlined, activeIcon: Icons.cloud_upload, label: 'Sync'),
  ];

  @override
  Widget build(BuildContext context) {
    final idx = navigationShell.currentIndex;
    return Scaffold(
      body: navigationShell,
      bottomNavigationBar: BottomNavigationBar(
        currentIndex:        idx,
        onTap:               navigationShell.goBranch,
        type:                BottomNavigationBarType.fixed,
        selectedItemColor:   AppColors.primary,
        unselectedItemColor: AppColors.textMuted,
        backgroundColor:     AppColors.surfaceCard,
        elevation:           8,
        selectedLabelStyle:   const TextStyle(fontSize: 11, fontWeight: FontWeight.w700),
        unselectedLabelStyle: const TextStyle(fontSize: 11),
        items: _tabs
            .map((t) => BottomNavigationBarItem(
                  icon:       Icon(t.icon),
                  activeIcon: Icon(t.activeIcon),
                  label:      t.label,
                ))
            .toList(),
      ),
    );
  }
}

class _TabItem {
  final IconData icon;
  final IconData activeIcon;
  final String   label;
  const _TabItem({required this.icon, required this.activeIcon, required this.label});
}
