import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'features/camera/camera_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProviderScope(child: _App()));
}

class _App extends StatelessWidget {
  const _App();

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title:                    'AnemiaguardV2',
      debugShowCheckedModeBanner: false,
      theme:                    ThemeData.dark(useMaterial3: true),
      // Punto de entrada temporal para probar la cámara.
      // TODO: reemplazar con el router completo (GoRouter) cuando se implemente
      //       el resto de la app.
      home: CameraScreen(
        onImageCaptured: (path) {
          debugPrint('[Cámara] Imagen capturada: $path');
          // TODO: navegar a PhotoReviewScreen(imagePath: path)
        },
        onClose: () => debugPrint('[Cámara] Cerrado'),
      ),
    );
  }
}
