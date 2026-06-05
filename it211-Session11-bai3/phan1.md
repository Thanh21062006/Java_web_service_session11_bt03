Phần 1 — Phân tích logic kịch bản phức tạp

Giả sử có kịch bản sau:

Người dùng A thêm sản phẩm X vào giỏ hàng với số lượng 5.
Tại thời điểm đó, tồn kho của sản phẩm X là 10.
Sau đó, người dùng B mua 3 sản phẩm X.
Tồn kho thực tế của sản phẩm X giảm từ 10 xuống còn 7.
Người dùng A tiếp tục cập nhật sản phẩm X trong giỏ từ 5 lên 8.

Theo nghiệp vụ:

Người dùng chỉ có thể thêm hoặc cập nhật số lượng sản phẩm nếu tồn kho hiện tại đủ đáp ứng yêu cầu.

Ở bước 5, người dùng A muốn cập nhật lên 8, nhưng tồn kho hiện tại chỉ còn 7. Vì vậy ShoppingCartService phải từ chối thao tác này.

Nếu service không được thiết kế kỹ, có thể xảy ra các lỗi sau:

1. Dùng tồn kho cũ thay vì tồn kho hiện hành

Nếu service chỉ dựa vào dữ liệu cũ trong cart, ví dụ lúc thêm sản phẩm tồn kho là 10, thì service có thể cho phép cập nhật lên 8.

Điều này gây lỗi overselling, vì hệ thống cho phép người dùng mua nhiều hơn số lượng thực tế còn lại.

Hành vi đúng là:

productRepository.findById(productId)

phải được gọi lại khi cập nhật giỏ hàng để lấy tồn kho mới nhất.

2. Không kiểm tra số lượng dương

Nếu người dùng cập nhật quantity thành 0 hoặc số âm, ví dụ:

updateProductQuantity(userId, productId, 0);
updateProductQuantity(userId, productId, -2);

thì giỏ hàng sẽ có dữ liệu sai.

Theo nghiệp vụ, số lượng sản phẩm trong giỏ phải luôn:

quantity > 0

Nếu không kiểm tra, hệ thống có thể lưu cart item với quantity bằng 0 hoặc âm, gây sai tổng tiền và sai logic checkout.

3. Dùng giá cũ trong giỏ thay vì giá hiện hành

Ví dụ sản phẩm X được thêm vào giỏ khi giá là 100_000.

Sau đó admin cập nhật giá sản phẩm thành 120_000.

Khi người dùng cập nhật giỏ hàng, service phải dùng giá mới nhất từ Product, không nên tiếp tục dùng giá cũ trong CartItem.

Nếu không, tổng tiền trong giỏ hàng sẽ sai và người dùng có thể thanh toán với giá không còn hợp lệ.

4. Sản phẩm bị xóa khỏi hệ thống nhưng vẫn còn trong giỏ

Ví dụ sản phẩm X đã bị xóa khỏi database, nhưng trong giỏ hàng của người dùng vẫn còn CartItem chứa productId = X.

Khi người dùng cập nhật quantity, service nên báo lỗi rõ ràng:

IllegalArgumentException("Product not found")

Nhưng khi người dùng muốn xóa sản phẩm đó khỏi giỏ, service nên cho phép xóa dựa trên productId trong cart, không nên bắt buộc sản phẩm phải còn tồn tại trong ProductRepository.

Nếu bắt buộc gọi productRepository.findById() khi xóa, người dùng có thể bị kẹt với một sản phẩm lỗi trong giỏ hàng và không thể xóa nó.