# Permisos de plataforma requeridos

## Android — `android/app/src/main/AndroidManifest.xml`

Agregar dentro de `<manifest>` (antes de `<application>`):

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />

<uses-feature android:name="android.hardware.camera" android:required="false" />
```

En `android/app/build.gradle`, asegurarse de:
```groovy
android {
    compileSdkVersion 34
    defaultConfig {
        minSdkVersion 21   // requerido por camera plugin
    }
}
```

## iOS — `ios/Runner/Info.plist`

Agregar dentro del `<dict>` raíz:

```xml
<key>NSCameraUsageDescription</key>
<string>Se necesita la cámara para capturar la imagen de la conjuntiva ocular del niño.</string>

<key>NSPhotoLibraryUsageDescription</key>
<string>Se necesita acceso a la galería para importar una imagen de la conjuntiva ocular.</string>
```

## Configuración de permission_handler (Android)

En `android/app/build.gradle` agregar dentro de `android {}`:

```groovy
compileOptions {
    sourceCompatibility JavaVersion.VERSION_1_8
    targetCompatibility JavaVersion.VERSION_1_8
}
```

En `android/gradle.properties`:

```
android.useAndroidX=true
android.enableJetifier=true
```
