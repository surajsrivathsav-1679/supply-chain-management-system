package supply.chain.management.model;

import supply.chain.management.exception.ValidationException;
import supply.chain.management.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents an inventory product record linked to a supplier and manufacturer.
 */
public class Product {

    private int productId;
    private String sku;
    private String productName;
    private String category;
    private int supplierId;
    private String supplierName;
    private int manufacturerId;
    private String manufacturerName;
    private BigDecimal cost;
    private int quantity;
    private int reorderLevel;
    private LocalDate dispatchDate;
    private boolean archived;

    public Product() {
        this.category = "General";
        this.cost = BigDecimal.ZERO;
        this.reorderLevel = 25;
    }

    public void validate() {
        this.productName = ValidationUtil.requireNonBlank(this.productName, "Product name");
        this.sku = this.sku == null ? "" : this.sku.trim().toUpperCase();
        this.category = (this.category == null || this.category.trim().isEmpty())
                ? "General" : this.category.trim();
        if (this.supplierId <= 0) {
            throw new ValidationException("Please select a valid supplier.");
        }
        if (this.manufacturerId <= 0) {
            throw new ValidationException("Please select a valid manufacturer.");
        }
        if (this.cost == null || this.cost.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Product cost cannot be negative.");
        }
        if (this.quantity < 0) {
            throw new ValidationException("Product quantity cannot be negative.");
        }
        if (this.reorderLevel < 0) {
            throw new ValidationException("Reorder level cannot be negative.");
        }
    }

    public BigDecimal calculateInventoryValue() {
        if (cost == null) {
            return BigDecimal.ZERO;
        }
        return cost.multiply(BigDecimal.valueOf(quantity));
    }

    public String getStockStatus() {
        if (quantity == 0) {
            return "OUT_OF_STOCK";
        }
        if (quantity <= reorderLevel) {
            return "LOW_STOCK";
        }
        return "IN_STOCK";
    }

    public boolean isLowStock() {
        return !archived && quantity <= reorderLevel;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public int getManufacturerId() {
        return manufacturerId;
    }

    public void setManufacturerId(int manufacturerId) {
        this.manufacturerId = manufacturerId;
    }

    public String getManufacturerName() {
        return manufacturerName;
    }

    public void setManufacturerName(String manufacturerName) {
        this.manufacturerName = manufacturerName;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public LocalDate getDispatchDate() {
        return dispatchDate;
    }

    public void setDispatchDate(LocalDate dispatchDate) {
        this.dispatchDate = dispatchDate;
    }

    public boolean isArchived() {
        return archived;
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    @Override
    public String toString() {
        String code = (sku != null && !sku.isEmpty()) ? "[" + sku + "] " : "";
        return code + productName + " (Qty: " + quantity + ")";
    }
}
