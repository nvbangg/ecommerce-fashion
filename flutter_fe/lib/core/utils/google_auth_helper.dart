import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/foundation.dart';

class GoogleAuthHelper {
  static final FirebaseAuth _auth = FirebaseAuth.instance;

  /// Đăng nhập bằng tài khoản Google đã cấu hình trên Firebase Console
  static Future<String?> signInWithGoogle() async {
    try {
      // Mở popup chọn Google account do Firebase quản lý
      final userCredential = await _auth.signInWithProvider(
        GoogleAuthProvider(),
      );

      // Lấy tokenId để gửi lên backend Spring Boot
      final idToken = await userCredential.user?.getIdToken();

      return idToken; // BE cần tokenId này
    } catch (e) {
      debugPrint('❌ Google login error: $e');
      return null;
    }
  }

  static Future<void> signOut() async {
    await _auth.signOut();
  }
}
