package com.ecommerce.inventory.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.inventory.dto.CategoryResponse;
import com.ecommerce.inventory.dto.CreateCategoryRequest;
import com.ecommerce.inventory.dto.CreateProductRequest;
import com.ecommerce.inventory.dto.CreateWarehouseRequest;
import com.ecommerce.inventory.dto.ProductResponse;
import com.ecommerce.inventory.dto.WarehouseResponse;
import com.ecommerce.inventory.entity.Category;
import com.ecommerce.inventory.entity.Product;
import com.ecommerce.inventory.entity.Warehouse;
import com.ecommerce.inventory.exception.ConflictException;
import com.ecommerce.inventory.exception.NotFoundException;
import com.ecommerce.inventory.mapper.InventoryMapper;
import com.ecommerce.inventory.repository.CategoryRepository;
import com.ecommerce.inventory.repository.ProductRepository;
import com.ecommerce.inventory.repository.WarehouseRepository;

/** Categories, products and warehouses. */
@Service
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;

    public CatalogService(CategoryRepository categoryRepository, ProductRepository productRepository,
            WarehouseRepository warehouseRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.warehouseRepository = warehouseRepository;
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new ConflictException("Category slug '" + request.slug() + "' already exists");
        }
        Category parent = request.parentId() == null ? null : findCategory(request.parentId());
        return InventoryMapper.toResponse(categoryRepository.save(new Category(request.name(), request.slug(), parent)));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categoryRepository.findAll().stream().map(InventoryMapper::toResponse).toList();
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (productRepository.existsBySku(request.sku())) {
            throw new ConflictException("Product SKU '" + request.sku() + "' already exists");
        }
        Category category = request.categoryId() == null ? null : findCategory(request.categoryId());
        Product product = new Product(request.sku(), category, request.name(), request.description(),
                request.price(), request.currency());
        return InventoryMapper.toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return productRepository.findById(id)
                .map(InventoryMapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Product", id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> listProducts(Long categoryId, Pageable pageable) {
        Page<Product> page = categoryId == null
                ? productRepository.findByActiveTrue(pageable)
                : productRepository.findByActiveTrueAndCategoryId(categoryId, pageable);
        return page.map(InventoryMapper::toResponse);
    }

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
        if (warehouseRepository.existsByCode(request.code())) {
            throw new ConflictException("Warehouse code '" + request.code() + "' already exists");
        }
        Warehouse warehouse = new Warehouse(request.code(), request.name(), request.city(), request.country());
        return InventoryMapper.toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> listWarehouses() {
        return warehouseRepository.findAll().stream().map(InventoryMapper::toResponse).toList();
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Category", id));
    }
}
