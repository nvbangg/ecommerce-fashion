import 'product_image.dart';
import 'product_variant.dart';

class Product {
  final String id;
  final String name;
  final String slug;
  final String description;
  final double price;
  final String categoryId;
  final String? categoryName;
  final bool isActive;
  final List<ProductImage> images;
  final List<ProductVariant> variants;

  Product({
    required this.id,
    required this.name,
    required this.slug,
    required this.description,
    required this.price,
    required this.categoryId,
    this.categoryName,
    required this.isActive,
    required this.images,
    required this.variants,
  });

  factory Product.fromJson(Map<String, dynamic> json) => Product(
    id: json['id'],
    name: json['name'],
    slug: json['slug'],
    description: json['description'] ?? '',
    price: (json['price'] ?? 0).toDouble(),
    categoryId: json['categoryId'],
    categoryName: json['categoryName'],
    isActive: json['isActive'] ?? true,
    images:
        (json['images'] as List<dynamic>?)
            ?.map((e) => ProductImage.fromJson(e))
            .toList() ??
        [],
    variants:
        (json['variants'] as List<dynamic>?)
            ?.map((e) => ProductVariant.fromJson(e))
            .toList() ??
        [],
  );
}
