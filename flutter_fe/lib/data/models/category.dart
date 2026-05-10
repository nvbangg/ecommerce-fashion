class Category {
  final String id;
  final String name;
  final String slug;
  final String? parentId;
  final String? parentSlug;

  Category({
    required this.id,
    required this.name,
    required this.slug,
    this.parentId,
    this.parentSlug,
  });

  factory Category.fromJson(Map<String, dynamic> json) => Category(
        id: json['id'],
        name: json['name'],
        slug: json['slug'],
        parentId: json['parentId'],
        parentSlug: json['parentSlug'],
      );
}
