import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

class RegisterForm {
  final String nombres;
  final String apellidos;
  final String email;
  final String password;
  final String zona;
  final String role;
  final bool   consentimiento;

  const RegisterForm({
    this.nombres        = '',
    this.apellidos      = '',
    this.email          = '',
    this.password       = '',
    this.zona           = '',
    this.role           = 'PROMOTOR',
    this.consentimiento = false,
  });

  RegisterForm copyWith({
    String? nombres, String? apellidos, String? email,
    String? password, String? zona, String? role, bool? consentimiento,
  }) => RegisterForm(
    nombres:        nombres        ?? this.nombres,
    apellidos:      apellidos      ?? this.apellidos,
    email:          email          ?? this.email,
    password:       password       ?? this.password,
    zona:           zona           ?? this.zona,
    role:           role           ?? this.role,
    consentimiento: consentimiento ?? this.consentimiento,
  );

  Map<String, dynamic> toJson() => {
    'firstName': nombres,
    'lastName':  apellidos,
    'email':     email,
    'password':  password,
    'zona':      zona,
    'role':      role,
  };
}

class RegisterState {
  final int              step;
  final RegisterForm     form;
  final AsyncValue<void> submitState;

  const RegisterState({
    this.step        = 0,
    this.form        = const RegisterForm(),
    this.submitState = const AsyncData(null),
  });

  RegisterState copyWith({
    int? step, RegisterForm? form, AsyncValue<void>? submitState,
  }) => RegisterState(
    step:        step        ?? this.step,
    form:        form        ?? this.form,
    submitState: submitState ?? this.submitState,
  );
}

final registerProvider =
    StateNotifierProvider.autoDispose<RegisterNotifier, RegisterState>(
  (ref) => RegisterNotifier(ref.read(apiClientProvider)),
);

class RegisterNotifier extends StateNotifier<RegisterState> {
  final ApiClient _api;
  RegisterNotifier(this._api) : super(const RegisterState());

  void updateForm(RegisterForm form) => state = state.copyWith(form: form);

  void nextStep() {
    if (state.step < 2) state = state.copyWith(step: state.step + 1);
  }

  void prevStep() {
    if (state.step > 0) state = state.copyWith(step: state.step - 1);
  }

  Future<String?> submit() async {
    state = state.copyWith(submitState: const AsyncLoading());
    try {
      await _api.register(state.form.toJson());
      state = state.copyWith(submitState: const AsyncData(null));
      return state.form.email;
    } catch (e, st) {
      state = state.copyWith(submitState: AsyncError(e, st));
      return null;
    }
  }
}
