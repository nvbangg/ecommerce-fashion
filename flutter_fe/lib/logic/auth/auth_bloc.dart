import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:flutter_fe/data/services/auth_api.dart';
import 'package:flutter_fe/core/utils/google_auth_helper.dart';
import 'package:flutter_fe/data/dto/auth/social_login_request.dart';
import 'package:flutter_fe/logic/auth/auth_event.dart';
import 'package:flutter_fe/logic/auth/auth_state.dart';

class AuthBloc extends Bloc<AuthEvent, AuthState> {
  final AuthApi api;

  AuthBloc(this.api) : super(AuthInitial()) {
    on<LoginRequested>(_onLogin);
    on<RegisterRequested>(_onRegister);
    on<GoogleLoginRequested>(_onGoogleLogin);
    on<LogoutRequested>((event, emit) => emit(AuthLoggedOut()));
  }

  Future<void> _onLogin(LoginRequested event, Emitter<AuthState> emit) async {
    emit(AuthLoading());
    try {
      final res = await api.login(event.request);
      emit(AuthAuthenticated(res.user, res.accessToken));
    } catch (e) {
      emit(AuthError(e.toString()));
    }
  }

  Future<void> _onRegister(
    RegisterRequested event,
    Emitter<AuthState> emit,
  ) async {
    emit(AuthLoading());
    try {
      final res = await api.register(event.request);
      emit(AuthAuthenticated(res.user, res.accessToken));
    } catch (e) {
      emit(AuthError(e.toString()));
    }
  }

  Future<void> _onGoogleLogin(
    GoogleLoginRequested event,
    Emitter<AuthState> emit,
  ) async {
    emit(AuthLoading());
    try {
      final idToken = await GoogleAuthHelper.signInWithGoogle();
      if (idToken == null) {
        emit(AuthError('Google login cancelled.'));
        return;
      }

      final req = SocialLoginRequest(idToken: idToken, provider: 'GOOGLE');

      final res = await api.socialLogin(req);
      emit(AuthAuthenticated(res.user, res.accessToken));
    } catch (e) {
      emit(AuthError('Google login failed: $e'));
    }
  }
}
