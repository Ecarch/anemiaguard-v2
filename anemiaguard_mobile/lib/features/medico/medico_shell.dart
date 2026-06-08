import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import '../../core/theme/app_colors.dart';

class MedicoShell extends StatelessWidget {
  final StatefulNavigationShell navigationShell;
  const MedicoShell({super.key, required this.navigationShell});

  static const _tabs = [
    _TabItem(
        icon:       Icons.home_outlined,
        activeIcon: Icons.home,
        label:      'Inicio'),
    _TabItem(
        icon:       Icons.medical_services_outlined,
        activeIcon: Icons.medical_services,
        label:      'Derivaciones'),
    _TabItem(
        icon:       Icons.person_outline,
        activeIcon: Icons.person,
        label:      'Perfil'),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: navigationShell,
      bottomNavigationBar: BottomNavigationBar(
        currentIndex:        navigationShell.currentIndex,
        onTap:               navigationShell.goBranch,
        type:                BottomNavigationBarType.fixed,
        selectedItemColor:   AppColors.clinical,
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
  const _TabItem(
      {required this.icon, required this.activeIcon, required this.label});
}
