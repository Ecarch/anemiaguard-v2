class AuthState {
  final String? accessToken;
  final String? role;
  final String? userId;
  final bool    isLoading;

  const AuthState({
    this.accessToken,
    this.role,
    this.userId,
    this.isLoading = false,
  });

  bool get isAuthenticated => accessToken != null;

  AuthState copyWith({
    String? accessToken,
    String? role,
    String? userId,
    bool?   isLoading,
    bool    clearToken = false,
  }) => AuthState(
    accessToken: clearToken ? null : (accessToken ?? this.accessToken),
    role:        clearToken ? null : (role        ?? this.role),
    userId:      clearToken ? null : (userId      ?? this.userId),
    isLoading:   isLoading  ?? this.isLoading,
  );
}
