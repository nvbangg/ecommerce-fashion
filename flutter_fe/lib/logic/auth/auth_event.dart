import 'package:flutter_fe/data/dto/auth/login_request.dart';
import 'package:flutter_fe/data/dto/auth/register_request.dart';

abstract class AuthEvent {}

class LoginRequested extends AuthEvent {
  final LoginRequest request;
  LoginRequested(this.request);
}

class RegisterRequested extends AuthEvent {
  final RegisterRequest request;
  RegisterRequested(this.request);
}

class GoogleLoginRequested extends AuthEvent {}

class LogoutRequested extends AuthEvent {}
