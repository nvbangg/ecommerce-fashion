abstract class ProductEvent {}

class LoadProducts extends ProductEvent {}

class LoadProductDetail extends ProductEvent {
  final String slug;
  LoadProductDetail(this.slug);
}
