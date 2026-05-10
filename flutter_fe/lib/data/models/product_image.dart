class ProductImage {
  final String id;
  final String productId;
  final String color;
  final String url;
  final bool isThumbnail;

  ProductImage({
    required this.id,
    required this.productId,
    required this.color,
    required this.url,
    required this.isThumbnail,
  });

  factory ProductImage.fromJson(Map<String, dynamic> json) => ProductImage(
    id: json['id'],
    productId: json['productId'],
    color: json['color'],
    url: json['url'],
    isThumbnail: json['isThumbnail'] ?? false,
  );
}
