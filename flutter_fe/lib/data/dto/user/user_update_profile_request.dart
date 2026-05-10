class UserUpdateProfileRequest {
  final String fullName;
  final String phone;
  final String address;

  UserUpdateProfileRequest({
    required this.fullName,
    required this.phone,
    required this.address,
  });

  Map<String, dynamic> toJson() => {
    'fullName': fullName,
    'phone': phone,
    'address': address,
  };
}
