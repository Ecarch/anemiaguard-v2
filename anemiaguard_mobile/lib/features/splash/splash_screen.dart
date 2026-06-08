import 'package:flutter/material.dart';
import '../../core/theme/app_colors.dart';

class SplashScreen extends StatelessWidget {
  const SplashScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.primary,
      body: Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              width:  80,
              height: 80,
              decoration: BoxDecoration(
                color:        Colors.white.withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(22),
              ),
              child: const Icon(
                Icons.health_and_safety,
                color: Colors.white,
                size:  44,
              ),
            ),
            const SizedBox(height: 24),
            const Text(
              'AnemiaguardV2',
              style: TextStyle(
                fontSize:      26,
                fontWeight:    FontWeight.w800,
                color:         Colors.white,
                letterSpacing: 0.5,
              ),
            ),
            const SizedBox(height: 6),
            const Text(
              'Detección temprana de anemia',
              style: TextStyle(fontSize: 13, color: Colors.white60),
            ),
            const SizedBox(height: 64),
            const CircularProgressIndicator(
              color:       Colors.white54,
              strokeWidth: 2,
            ),
          ],
        ),
      ),
    );
  }
}
