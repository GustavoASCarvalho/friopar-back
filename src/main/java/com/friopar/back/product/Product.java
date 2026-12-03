package com.friopar.back.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.envers.Audited;

@Entity
@Audited
@Table(name = "products")
public class Product {

    public static final String ID_PREFIX = "PRD-";

    @Id
    private String id;

    private String code;

    private String name;

    private String brand;

    private String specs;

    private BigDecimal price;

    @Column(name = "old_price")
    private BigDecimal oldPrice;

    @Column(name = "in_stock")
    private boolean inStock;

    @Column(name = "stock_quantity")
    private Integer stockQuantity;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "category_name")
    private String categoryName;

    private boolean hidden;

    private boolean featured;

    @Column(name = "featured_order")
    private Integer featuredOrder;

    private String note;

    @Column(name = "weight_kg")
    private BigDecimal weightKg;

    @Column(name = "width_cm")
    private Integer widthCm;

    @Column(name = "height_cm")
    private Integer heightCm;

    @Column(name = "length_cm")
    private Integer lengthCm;

    private String ncm;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Product() {}

    public Product(String code, String name, String brand, String specs, BigDecimal price, BigDecimal oldPrice,
                    boolean inStock, Integer stockQuantity, String imageUrl, String categoryName,
                    boolean hidden, boolean featured, Integer featuredOrder, String note,
                    BigDecimal weightKg, Integer widthCm, Integer heightCm, Integer lengthCm, String ncm) {
        this.id = ID_PREFIX + UUID.randomUUID();
        this.createdAt = Instant.now();
        apply(code, name, brand, specs, price, oldPrice, inStock, stockQuantity, imageUrl, categoryName,
            hidden, featured, featuredOrder, note, weightKg, widthCm, heightCm, lengthCm, ncm);
    }

    public void apply(String code, String name, String brand, String specs, BigDecimal price, BigDecimal oldPrice,
                       boolean inStock, Integer stockQuantity, String imageUrl, String categoryName,
                       boolean hidden, boolean featured, Integer featuredOrder, String note,
                       BigDecimal weightKg, Integer widthCm, Integer heightCm, Integer lengthCm, String ncm) {
        this.code = code;
        this.name = name;
        this.brand = brand;
        this.specs = specs;
        this.price = price;
        this.oldPrice = oldPrice;
        this.inStock = inStock;
        this.stockQuantity = stockQuantity;
        this.imageUrl = imageUrl;
        this.categoryName = categoryName;
        this.hidden = hidden;
        this.featured = featured;
        this.featuredOrder = featuredOrder;
        this.note = note;
        this.weightKg = weightKg;
        this.widthCm = widthCm;
        this.heightCm = heightCm;
        this.lengthCm = lengthCm;
        this.ncm = ncm;
        this.updatedAt = Instant.now();
    }

    public void applyBulkPatch(BigDecimal price, Integer stockQuantity, Boolean hidden) {
        if (price != null) this.price = price;
        if (stockQuantity != null) this.stockQuantity = stockQuantity;
        if (hidden != null) this.hidden = hidden;
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public String getSpecs() {
        return specs;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getOldPrice() {
        return oldPrice;
    }

    public boolean isInStock() {
        return inStock;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void decreaseStock(int quantity) {
        if (stockQuantity == null) {
            return;
        }
        this.stockQuantity -= quantity;
        if (this.stockQuantity <= 0) {
            this.inStock = false;
        }
        this.updatedAt = Instant.now();
    }

    public void increaseStock(int quantity) {
        if (stockQuantity == null) {
            return;
        }
        boolean wasOut = this.stockQuantity <= 0;
        this.stockQuantity += quantity;
        if (wasOut && this.stockQuantity > 0) {
            this.inStock = true;
        }
        this.updatedAt = Instant.now();
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public boolean isHidden() {
        return hidden;
    }

    public boolean isFeatured() {
        return featured;
    }

    public Integer getFeaturedOrder() {
        return featuredOrder;
    }

    public String getNote() {
        return note;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public Integer getWidthCm() {
        return widthCm;
    }

    public Integer getHeightCm() {
        return heightCm;
    }

    public Integer getLengthCm() {
        return lengthCm;
    }

    public String getNcm() {
        return ncm;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
