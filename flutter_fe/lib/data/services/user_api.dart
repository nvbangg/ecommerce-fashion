
import 'package:flutter_fe/core/constants/api_endpoints.dart';
import 'package:flutter_fe/core/network/api_client.dart';
import 'package:flutter_fe/data/models/user.dart';
import 'package:flutter_fe/data/dto/user/user_change_password_request.dart';
import 'package:flutter_fe/data/dto/user/user_update_avatar_request.dart';
import 'package:flutter_fe/data/dto/user/user_update_profile_request.dart';

class UserApi {
  final ApiClient _client = ApiClient();

  Future<User> getProfile() async {
    final res = await _client.get(ApiEndpoints.profileMe);
    return User.fromJson(res.data);
  }

  Future<User> updateProfile(UserUpdateProfileRequest req) async {
    final res = await _client.put(ApiEndpoints.profileUpdate, data: req.toJson());
    return User.fromJson(res.data);
  }

  Future<void> changePassword(UserChangePasswordRequest req) async {
    await _client.put(ApiEndpoints.profilePassword, data: req.toJson());
  }

  Future<User> updateAvatar(UserUpdateAvatarRequest req) async {
    final formData = await req.toFormData();
    final res = await _client.putFormData(ApiEndpoints.profileAvatar, formData);
    return User.fromJson(res.data);
  }

  Future<void> deleteAccount() async {
    await _client.delete(ApiEndpoints.profileDelete);
  }
}
