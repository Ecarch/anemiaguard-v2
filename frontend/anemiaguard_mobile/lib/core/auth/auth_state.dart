class AuthState {
  final String? accessToken;
  final String? role;
  final String? userId;
  final String? displayName;
  final bool    isLoading;

  const AuthState({
    this.accessToken,
    this.role,
    this.userId,
    this.displayName,
    this.isLoading = false,
  });

  bool get isAuthenticated => accessToken != null;

  AuthState copyWith({
    String? accessToken,
    String? role,
    String? userId,
    String? displayName,
    bool?   isLoading,
    bool    clearToken = false,
  }) => AuthState(
    accessToken:  clearToken ? null : (accessToken  ?? this.accessToken),
    role:         clearToken ? null : (role          ?? this.role),
    userId:       clearToken ? null : (userId        ?? this.userId),
    displayName:  clearToken ? null : (displayName   ?? this.displayName),
    isLoading:    isLoading  ?? this.isLoading,
  );
}
