import 'dart:io';
import 'package:dio/dio.dart';

class UserUpdateAvatarRequest {
  final File imageFile;

  UserUpdateAvatarRequest(this.imageFile);

  Future<FormData> toFormData() async {
    return FormData.fromMap({
      'file': await MultipartFile.fromFile(
        imageFile.path,
        filename: imageFile.path.split('/').last,
      ),
    });
  }
}
