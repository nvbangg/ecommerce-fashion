import 'package:flutter_fe/core/constants/api_endpoints.dart';
import 'package:flutter_fe/core/network/api_client.dart';
import 'package:flutter_fe/data/models/product.dart';

class ProductApi {
  final ApiClient _client = ApiClient();

  Future<List<Product>> getAllProducts() async {
    final res = await _client.get(ApiEndpoints.userProducts);
    final data = res.data as List;
    return data.map((e) => Product.fromJson(e)).toList();
  }

  Future<Product> getProductDetail(String slug) async {
    final res = await _client.get(ApiEndpoints.userProductDetail(slug));
    return Product.fromJson(res.data);
  }
}
