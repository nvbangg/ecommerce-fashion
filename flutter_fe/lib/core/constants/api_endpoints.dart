/// 📡 Trendify API Endpoints (Flutter Mobile)
/// Backend base URL: https://trendify-cxl8.onrender.com/api/

class ApiEndpoints {
  // 🌐 Base URL
  static const String base = 'https://trendify-cxl8.onrender.com/api/';

  // ========== AUTH ==========
  static const String authRegister = '${base}auth/register';
  static const String authLogin = '${base}auth/login';
  static const String authSocialLogin = '${base}auth/social-login';
  static const String authRefresh = '${base}auth/refresh';
  static const String authForgotPassword = '${base}auth/forgot-password';
  static const String authResetPassword = '${base}auth/reset-password';

  // ========== PROFILE ==========
  static const String profileMe = '${base}users/me';
  static const String profileUpdate = '${base}users/me';
  static const String profileAvatar = '${base}users/me/avatar';
  static const String profilePassword = '${base}users/me/password';
  static const String profileDelete = '${base}users/me';

  // ========== USER ==========
  static const String userCategories = '${base}user/categories';
  static const String userProducts = '${base}user/products';
  static String userProductDetail(String slug) =>
      '${base}user/products/detail/$slug';
  static const String userCoupons = '${base}user/coupons';
  static const String userBlogs = '${base}user/blogs';
  static const String userCart = '${base}user/cart';
  static const String userOrders = '${base}user/orders';
  static const String userOrderMe = '${base}user/orders/me';
  static String userOrderStatus(String orderCode) =>
      '${base}user/orders/$orderCode/status';
  static const String userReturns = '${base}user/returns';
  static const String userReturnMe = '${base}user/returns/me';
  static String userReturnDetail(String orderCode) =>
      '${base}user/returns/$orderCode';
}
