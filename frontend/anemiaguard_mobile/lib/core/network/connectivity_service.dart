import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

/// Emits `true` when online, `false` when offline.
/// connectivity_plus v6: both checkConnectivity() and onConnectivityChanged
/// return List<ConnectivityResult>.
final connectivityStreamProvider = StreamProvider.autoDispose<bool>((ref) async* {
  final initial = await Connectivity().checkConnectivity();
  yield !initial.contains(ConnectivityResult.none);
  await for (final results in Connectivity().onConnectivityChanged) {
    yield !results.contains(ConnectivityResult.none);
  }
});

/// Synchronous bool derived from the stream; defaults to `false` until
/// the stream emits its first value.
final isOnlineProvider = Provider.autoDispose<bool>(
  (ref) => ref.watch(connectivityStreamProvider).valueOrNull ?? false,
);
