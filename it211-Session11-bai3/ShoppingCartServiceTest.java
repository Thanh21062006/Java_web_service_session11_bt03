package com.example.cart;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    private ShoppingCartService shoppingCartService;

    @BeforeEach
    void setUp() {
        shoppingCartService = new ShoppingCartService(productRepository, cartRepository);
    }

    @Test
    void addProductToCart_existingCartAndValidProduct_success() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        Product product = new Product(productId, "Keyboard", BigDecimal.valueOf(100000), 10);
        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 2);

        // Then
        assertThat(result.getItems()).hasSize(1);

        CartItem item = result.getItems().get(0);
        assertThat(item.getProductId()).isEqualTo(productId);
        assertThat(item.getQuantity()).isEqualTo(2);
        assertThat(item.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(100000));

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cart);
    }

    @Test
    void addProductToCart_cartNotFound_createNewCart_success() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        Product product = new Product(productId, "Mouse", BigDecimal.valueOf(50000), 5);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 1);

        // Then
        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getProductId()).isEqualTo(productId);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(1);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();

        assertThat(savedCart.getUserId()).isEqualTo(userId);
        assertThat(savedCart.getItems()).hasSize(1);
    }

    @Test
    void addProductToCart_existingItem_addQuantity_success() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        Product product = new Product(productId, "Monitor", BigDecimal.valueOf(2000000), 10);

        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());
        cart.getItems().add(new CartItem(productId, 2, BigDecimal.valueOf(1900000)));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        // Then
        assertThat(result.getItems()).hasSize(1);

        CartItem item = result.getItems().get(0);
        assertThat(item.getQuantity()).isEqualTo(5);

        // Giá phải được cập nhật theo giá hiện hành
        assertThat(item.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(2000000));

        verify(productRepository).findById(productId);
        verify(cartRepository).save(cart);
    }

    @Test
    void addProductToCart_quantityGreaterThanStock_throwsException() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        Product product = new Product(productId, "Laptop", BigDecimal.valueOf(15000000), 3);
        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        // When & Then
        assertThatThrownBy(() -> shoppingCartService.addProductToCart(userId, productId, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Insufficient stock");

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void addProductToCart_productNotFound_throwsException() {
        // Given
        String userId = "user-1";
        String productId = "product-not-found";

        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> shoppingCartService.addProductToCart(userId, productId, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product not found");

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).findByUserId(anyString());
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void addProductToCart_invalidQuantity_throwsException() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        // When & Then
        assertThatThrownBy(() -> shoppingCartService.addProductToCart(userId, productId, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be positive");

        verify(productRepository, never()).findById(anyString());
        verify(cartRepository, never()).findByUserId(anyString());
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_validQuantity_success() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        Product product = new Product(productId, "Headphone", BigDecimal.valueOf(300000), 10);

        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());
        cart.getItems().add(new CartItem(productId, 2, BigDecimal.valueOf(250000)));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        ShoppingCart result = shoppingCartService.updateProductQuantity(userId, productId, 4);

        // Then
        assertThat(result.getItems()).hasSize(1);

        CartItem item = result.getItems().get(0);
        assertThat(item.getQuantity()).isEqualTo(4);

        // Giá phải dùng giá hiện hành
        assertThat(item.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(300000));

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cart);
    }

    @Test
    void updateProductQuantity_stockReducedByAnotherUser_thenQuantityExceedsCurrentStock_throwsException() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        // User A hiện có 5 sản phẩm trong giỏ
        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());
        cart.getItems().add(new CartItem(productId, 5, BigDecimal.valueOf(100000)));

        // Sau đó user B mua bớt, tồn kho hiện tại chỉ còn 7
        Product productAfterStockReduced = new Product(productId, "Keyboard", BigDecimal.valueOf(100000), 7);

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.of(productAfterStockReduced));

        // User A cố cập nhật lên 8, vượt quá tồn kho hiện tại là 7
        // When & Then
        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(userId, productId, 8))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Insufficient stock");

        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);

        verify(cartRepository).findByUserId(userId);
        verify(productRepository).findById(productId);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void updateProductQuantity_productNotInCart_throwsException() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        Product product = new Product(productId, "Keyboard", BigDecimal.valueOf(100000), 10);
        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        // When & Then
        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(userId, productId, 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product is not in cart");

        verify(cartRepository).findByUserId(userId);
        verify(productRepository).findById(productId);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    void removeProductFromCart_existingProductInCart_success() {
        // Given
        String userId = "user-1";
        String productId = "product-1";

        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());
        cart.getItems().add(new CartItem(productId, 2, BigDecimal.valueOf(100000)));
        cart.getItems().add(new CartItem("product-2", 1, BigDecimal.valueOf(200000)));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, productId);

        // Then
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getProductId()).isEqualTo("product-2");

        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cart);

        // Xóa sản phẩm khỏi giỏ không cần kiểm tra ProductRepository
        verify(productRepository, never()).findById(anyString());
    }

    @Test
    void removeProductFromCart_productDeletedFromSystemButStillInCart_success() {
        // Given
        String userId = "user-1";
        String deletedProductId = "deleted-product";

        ShoppingCart cart = new ShoppingCart(userId, new ArrayList<>());
        cart.getItems().add(new CartItem(deletedProductId, 2, BigDecimal.valueOf(100000)));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, deletedProductId);

        // Then
        assertThat(result.getItems()).isEmpty();

        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cart);

        // Quan trọng:
        // Sản phẩm đã bị xóa khỏi ProductRepository vẫn phải xóa được khỏi cart.
        verify(productRepository, never()).findById(deletedProductId);
    }
}