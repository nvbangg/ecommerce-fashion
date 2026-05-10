import 'package:dio/dio.dart';

class AppException implements Exception {
  final String message;
  AppException(this.message);

  factory AppException.fromDioError(DioError error) {
    switch (error.type) {
      case DioErrorType.connectionTimeout:
        return AppException("Connection timeout");
      case DioErrorType.receiveTimeout:
        return AppException("Receive timeout");
      case DioErrorType.badResponse:
        return AppException(
          error.response?.data['message'] ?? "Bad response from server",
        );
      default:
        return AppException(error.message ?? "Unexpected error");
    }
  }

  @override
  String toString() => message;
}
