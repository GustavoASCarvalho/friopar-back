package com.friopar.back.admin;

import com.friopar.back.product.BulkProductPatchRequest;
import com.friopar.back.product.Product;
import com.friopar.back.product.ProductDto;
import com.friopar.back.product.ProductMapper;
import com.friopar.back.product.ProductRepository;
import com.friopar.back.product.ProductRequest;
import com.friopar.back.product.ProductService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductService productService;
    private final ProductRepository productRepository;
    private final ProductMapper mapper;

    public AdminProductController(ProductService productService, ProductRepository productRepository, ProductMapper mapper) {
        this.productService = productService;
        this.productRepository = productRepository;
        this.mapper = mapper;
    }

    @GetMapping
    public List<ProductDto> list() {
        return productService.getProducts();
    }

    @PostMapping
    public ProductDto create(@RequestBody ProductRequest request) {
        Product product = new Product(
            request.code(), request.name(), request.brand(), request.specs(), request.price(),
            request.oldPrice(), request.inStock(), request.stockQuantity(), request.imageUrl(),
            request.categoryName(), request.hidden(), request.featured(), request.featuredOrder(), request.note(),
            request.weightKg(), request.widthCm(), request.heightCm(), request.lengthCm(), request.ncm()
        );
        productRepository.save(product);
        return mapper.toDto(product);
    }

    @PutMapping("/{id}")
    public ProductDto update(@PathVariable String id, @RequestBody ProductRequest request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
        product.apply(
            request.code(), request.name(), request.brand(), request.specs(), request.price(),
            request.oldPrice(), request.inStock(), request.stockQuantity(), request.imageUrl(),
            request.categoryName(), request.hidden(), request.featured(), request.featuredOrder(), request.note(),
            request.weightKg(), request.widthCm(), request.heightCm(), request.lengthCm(), request.ncm()
        );
        productRepository.save(product);
        return mapper.toDto(product);
    }

    @PatchMapping("/bulk")
    public List<ProductDto> bulkUpdate(@RequestBody BulkProductPatchRequest request) {
        return request.items().stream().map(item -> {
            if (item.price() != null && item.price().signum() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preço inválido pro produto " + item.id() + ".");
            }
            if (item.stockQuantity() != null && item.stockQuantity() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estoque inválido pro produto " + item.id() + ".");
            }
            Product product = productRepository.findById(item.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado: " + item.id()));
            product.applyBulkPatch(item.price(), item.stockQuantity(), item.hidden());
            productRepository.save(product);
            return mapper.toDto(product);
        }).toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        if (!productRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado.");
        }
        productRepository.deleteById(id);
    }
}
