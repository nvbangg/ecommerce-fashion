class SocialLoginRequest {
  final String idToken;
  final String provider;

  SocialLoginRequest({required this.idToken, required this.provider});

  Map<String, dynamic> toJson() => {'idToken': idToken, 'provider': provider};
}
