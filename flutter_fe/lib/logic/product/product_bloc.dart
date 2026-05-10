import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:flutter_fe/data/services/product_api.dart';
import 'product_event.dart';
import 'product_state.dart';

class ProductBloc extends Bloc<ProductEvent, ProductState> {
  final ProductApi api;

  ProductBloc(this.api) : super(ProductInitial()) {
    on<LoadProducts>((event, emit) async {
      emit(ProductLoading());
      try {
        final products = await api.getAllProducts();
        emit(ProductLoaded(products));
      } catch (e) {
        emit(ProductError(e.toString()));
      }
    });

    on<LoadProductDetail>((event, emit) async {
      emit(ProductLoading());
      try {
        final product = await api.getProductDetail(event.slug);
        emit(ProductDetailLoaded(product));
      } catch (e) {
        emit(ProductError(e.toString()));
      }
    });
  }
}
