import 'package:flutter_fe/data/models/user.dart';

class AuthResponse {
  final String message;
  final User user;
  final String accessToken;
  final String refreshToken;

  AuthResponse({
    required this.message,
    required this.user,
    required this.accessToken,
    required this.refreshToken,
  });

  factory AuthResponse.fromJson(Map<String, dynamic> json) => AuthResponse(
    message: json['message'] ?? '',
    user: User.fromJson(json['user']),
    accessToken: json['accessToken'] ?? '',
    refreshToken: json['refreshToken'] ?? '',
  );
}
