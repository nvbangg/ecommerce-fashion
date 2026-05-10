import 'dart:io';

import 'package:flutter_fe/data/dto/user/user_change_password_request.dart';
import 'package:flutter_fe/data/dto/user/user_update_profile_request.dart';

abstract class UserEvent {}

class LoadProfile extends UserEvent {}

class UpdateProfile extends UserEvent {
  final UserUpdateProfileRequest request;
  UpdateProfile(this.request);
}

class ChangePassword extends UserEvent {
  final UserChangePasswordRequest request;
  ChangePassword(this.request);
}

class UpdateAvatar extends UserEvent {
  final File imageFile;
  UpdateAvatar(this.imageFile);
}

class DeleteAccount extends UserEvent {}
