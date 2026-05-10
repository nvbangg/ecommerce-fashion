class ProductVariant {
  final String id;
  final String productId;
  final String color;
  final String size;
  final int stock;

  ProductVariant({
    required this.id,
    required this.productId,
    required this.color,
    required this.size,
    required this.stock,
  });

  factory ProductVariant.fromJson(Map<String, dynamic> json) => ProductVariant(
    id: json['id'],
    productId: json['productId'],
    color: json['color'],
    size: json['size'],
    stock: json['stock'] ?? 0,
  );
}
