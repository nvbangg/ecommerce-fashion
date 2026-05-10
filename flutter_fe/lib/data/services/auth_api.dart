import 'package:flutter_fe/core/network/api_client.dart';
import 'package:flutter_fe/core/constants/api_endpoints.dart';
import 'package:flutter_fe/data/dto/auth/login_request.dart';
import 'package:flutter_fe/data/dto/auth/register_request.dart';
import 'package:flutter_fe/data/dto/auth/social_login_request.dart';
import 'package:flutter_fe/data/dto/auth/auth_response.dart';

class AuthApi {
  final ApiClient _client = ApiClient();

  // 🔑 Đăng nhập
  Future<AuthResponse> login(LoginRequest req) async {
    final res = await _client.post(ApiEndpoints.authLogin, data: req.toJson());
    return AuthResponse.fromJson(res.data);
  }

  // 🧾 Đăng ký
  Future<AuthResponse> register(RegisterRequest req) async {
    final res = await _client.post(
      ApiEndpoints.authRegister,
      data: req.toJson(),
    );
    return AuthResponse.fromJson(res.data);
  }

  // 🔐 Social login (Google)
  Future<AuthResponse> socialLogin(SocialLoginRequest req) async {
    final res = await _client.post(
      ApiEndpoints.authSocialLogin,
      data: req.toJson(),
    );
    return AuthResponse.fromJson(res.data);
  }

  // 🔁 Refresh token
  Future<AuthResponse> refresh(String refreshToken) async {
    final res = await _client.post(
      ApiEndpoints.authRefresh,
      data: {'refreshToken': refreshToken},
    );
    return AuthResponse.fromJson(res.data);
  }
}
