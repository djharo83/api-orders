//package com.djharo.api.order.impl;
//
//import com.djharo.api.order.entities.OrderEntity;
//import com.djharo.api.order.mapper.OrderMapper;
//import com.djharo.api.order.model.ProductDto;
//import com.djharo.api.order.repository.OrderEntityRepository;
//import com.djharo.api.order.service.impl.OrderServiceImpl;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.math.BigDecimal;
//import java.util.List;
//import java.util.Optional;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.*;
//
//@ExtendWith(MockitoExtension.class)
//class ProductServiceImplTest {
//
//    @Mock
//    private OrderEntityRepository orderEntityRepository;
//
//    @Mock
//    private OrderMapper orderMapper;
//
//    @InjectMocks
//    private OrderServiceImpl orderService;
//
//    private OrderEntity entity;
//    private ProductDto dto;
//
//    @BeforeEach
//    void setUp() {
//        entity = new ProductEntity();
//        entity.setId(1);
//        entity.setNombre("Teclado Mecánico RGB");
//        entity.setMarca("Corsair");
//        entity.setPrecio(new BigDecimal("89.99"));
//        entity.setStock(45);
//
//        dto = new ProductDto();
//        dto.setNombre("Teclado Mecánico RGB");
//        dto.setMarca("Corsair");
//        dto.setPrecio(new BigDecimal("89.99"));
//        dto.setStock(45);
//    }
//
//    @Test
//    @DisplayName("Debe retornar la lista de DTOs al buscar todos los productos")
//    void getAllProducts_ShouldReturnDtoList() {
//        // Given
//        when(orderEntityRepository.findAll()).thenReturn(List.of(entity));
//        when(productMapper.toProductDtoList(anyList())).thenReturn(List.of(dto));
//
//        // When
//        List<ProductDto> result = productService.getAllProducts();
//
//        // Then
//        assertNotNull(result);
//        assertEquals(1, result.size());
//        assertEquals("Teclado Mecánico RGB", result.getFirst().getNombre());// getFirst desde java 21
//        verify(orderEntityRepository, times(1)).findAll();
//    }
//
//    @Test
//    @DisplayName("Debe guardar un producto y retornar su DTO")
//    void saveProduct_ShouldSaveAndReturnDto() {
//        // Given
//        when(productMapper.toProductEntity(any(ProductDto.class))).thenReturn(entity);
//        when(orderEntityRepository.save(any(ProductEntity.class))).thenReturn(entity);
//        when(productMapper.toProductDto(any(ProductEntity.class))).thenReturn(dto);
//
//        // When
//        ProductDto result = productService.saveProduct(dto);
//
//        // Then
//        assertNotNull(result);
//        assertEquals("Teclado Mecánico RGB", result.getNombre());
//        verify(orderEntityRepository, times(1)).save(entity);
//    }
//
//    @Test
//    @DisplayName("Debe retornar un Optional con el DTO si el producto existe por ID")
//    void getProductById_WhenExists_ShouldReturnOptionalWithDto() {
//        // Given
//        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
//        when(productMapper.toProductDto(entity)).thenReturn(dto);
//
//        // When
//        Optional<ProductDto> result = productService.getProductById(1);
//
//        // Then
//        assertTrue(result.isPresent());
//        assertEquals("Teclado Mecánico RGB", result.get().getNombre());
//    }
//
//    @Test
//    @DisplayName("Debe retornar un Optional vacío si el producto no existe por ID")
//    void getProductById_WhenNotExists_ShouldReturnEmptyOptional() {
//        // Given
//        when(orderEntityRepository.findById(99)).thenReturn(Optional.empty());
//
//        // When
//        Optional<ProductDto> result = productService.getProductById(99);
//
//        // Then
//        assertTrue(result.isEmpty());
//    }
//
//    @Test
//    @DisplayName("Debe mapear, actualizar y retornar el DTO del producto modificado")
//    void updateProduct_WhenExists_ShouldUpdateAndReturnDto() {
//        // Given
//        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
//        when(orderEntityRepository.save(entity)).thenReturn(entity);
//        when(productMapper.toProductDto(entity)).thenReturn(dto);
//        //doNothing() porque updateEntityFromDto es un metodo void que modifica la referencia mutada
//        doNothing().when(productMapper).updateEntityFromDto(any(ProductDto.class), any(ProductEntity.class));
//
//        // When
//        Optional<ProductDto> result = productService.updateProduct(1, dto);
//
//        // Then
//        assertTrue(result.isPresent());
//        verify(productMapper, times(1)).updateEntityFromDto(dto, entity);
//        verify(orderEntityRepository, times(1)).save(entity);
//    }
//
//    @Test
//    @DisplayName("Debe retornar true si el producto a eliminar existe")
//    void deleteProduct_WhenExists_ShouldReturnTrue() {
//        // Given
//        when(orderEntityRepository.existsById(1)).thenReturn(true);
//        doNothing().when(orderEntityRepository).deleteById(1);
//
//        // When
//        boolean deleted = productService.deleteProduct(1);
//
//        // Then
//        assertTrue(deleted);
//        verify(orderEntityRepository, times(1)).deleteById(1);
//    }
//
//    @Test
//    @DisplayName("Debe retornar false si el producto a eliminar no existe")
//    void deleteProduct_WhenNotExists_ShouldReturnFalse() {
//        // Given
//        when(orderEntityRepository.existsById(99)).thenReturn(false);
//
//        // When
//        boolean deleted = productService.deleteProduct(99);
//
//        // Then
//        assertFalse(deleted);
//        verify(orderEntityRepository, never()).deleteById(anyInt());
//    }
//}
