import 'package:dio/dio.dart';
import 'package:flutter_fe/core/constants/api_endpoints.dart';
import 'package:flutter_fe/core/error/app_exception.dart';

class ApiClient {
  final Dio _dio = Dio(
    BaseOptions(
      baseUrl: ApiEndpoints.base,
      connectTimeout: const Duration(seconds: 10),
      receiveTimeout: const Duration(seconds: 10),
      headers: {'Content-Type': 'application/json'},
    ),
  );

  ApiClient() {
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) {
          final token = ''; // 🔐 lấy từ SecureStorage hoặc SharedPreferences
          if (token.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $token';
          }
          return handler.next(options);
        },
        onError: (e, handler) {
          throw AppException.fromDioError(e);
        },
      ),
    );
  }

  Future<Response> get(String path) async => await _dio.get(path);
  Future<Response> post(String path, {dynamic data}) async =>
      await _dio.post(path, data: data);
  Future<Response> put(String path, {dynamic data}) async =>
      await _dio.put(path, data: data);
  Future<Response> delete(String path) async => await _dio.delete(path);

  // ✅ Thêm hàm PUT multipart/form-data
  Future<Response> putFormData(String path, FormData formData) async =>
      await _dio.put(
        path,
        data: formData,
        options: Options(headers: {'Content-Type': 'multipart/form-data'}),
      );
}
