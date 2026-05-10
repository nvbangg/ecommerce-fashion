class User {
  final String id;
  final String fullName;
  final String email;
  final String? phone;
  final String? address;
  final String? avatarUrl;
  final String? roleId;
  final String? roleName;
  final double? hourlyRate;

  User({
    required this.id,
    required this.fullName,
    required this.email,
    this.phone,
    this.address,
    this.avatarUrl,
    this.roleId,
    this.roleName,
    this.hourlyRate,
  });

  factory User.fromJson(Map<String, dynamic> json) => User(
    id: json['id'] ?? '',
    fullName: json['fullName'] ?? '',
    email: json['email'] ?? '',
    phone: json['phone'],
    address: json['address'],
    avatarUrl: json['avatarUrl'],
    roleId: json['roleId'],
    roleName: json['roleName'],
    hourlyRate: (json['hourlyRate'] != null)
        ? (json['hourlyRate'] as num).toDouble()
        : null,
  );

  Map<String, dynamic> toJson() => {
    'id': id,
    'fullName': fullName,
    'email': email,
    'phone': phone,
    'address': address,
    'avatarUrl': avatarUrl,
    'roleId': roleId,
    'roleName': roleName,
    'hourlyRate': hourlyRate,
  };
}
