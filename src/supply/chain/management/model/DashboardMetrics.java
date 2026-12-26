package supply.chain.management.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Aggregated KPI metrics displayed on the dashboard and exported in analytics reports.
 */
public class DashboardMetrics {

    private int totalProducts;
    private int totalUnitsInStock;
    private int lowStockCount;
    private int supplierCount;
    private int manufacturerCount;
    private int retailerCount;
    private int activeOrderCount;
    private int inTransitShipmentCount;
    private int delayedShipmentCount;
    private BigDecimal totalInventoryValue = BigDecimal.ZERO;
    private BigDecimal totalOrderValue = BigDecimal.ZERO;
    private Map<String, Integer> ordersByStatus = new LinkedHashMap<>();
    private Map<String, Integer> shipmentsByStatus = new LinkedHashMap<>();

    public int getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(int totalProducts) {
        this.totalProducts = totalProducts;
    }

    public int getTotalUnitsInStock() {
        return totalUnitsInStock;
    }

    public void setTotalUnitsInStock(int totalUnitsInStock) {
        this.totalUnitsInStock = totalUnitsInStock;
    }

    public int getLowStockCount() {
        return lowStockCount;
    }

    public void setLowStockCount(int lowStockCount) {
        this.lowStockCount = lowStockCount;
    }

    public int getSupplierCount() {
        return supplierCount;
    }

    public void setSupplierCount(int supplierCount) {
        this.supplierCount = supplierCount;
    }

    public int getManufacturerCount() {
        return manufacturerCount;
    }

    public void setManufacturerCount(int manufacturerCount) {
        this.manufacturerCount = manufacturerCount;
    }

    public int getRetailerCount() {
        return retailerCount;
    }

    public void setRetailerCount(int retailerCount) {
        this.retailerCount = retailerCount;
    }

    public int getActiveOrderCount() {
        return activeOrderCount;
    }

    public void setActiveOrderCount(int activeOrderCount) {
        this.activeOrderCount = activeOrderCount;
    }

    public int getInTransitShipmentCount() {
        return inTransitShipmentCount;
    }

    public void setInTransitShipmentCount(int inTransitShipmentCount) {
        this.inTransitShipmentCount = inTransitShipmentCount;
    }

    public int getDelayedShipmentCount() {
        return delayedShipmentCount;
    }

    public void setDelayedShipmentCount(int delayedShipmentCount) {
        this.delayedShipmentCount = delayedShipmentCount;
    }

    public BigDecimal getTotalInventoryValue() {
        return totalInventoryValue;
    }

    public void setTotalInventoryValue(BigDecimal totalInventoryValue) {
        this.totalInventoryValue = totalInventoryValue;
    }

    public BigDecimal getTotalOrderValue() {
        return totalOrderValue;
    }

    public void setTotalOrderValue(BigDecimal totalOrderValue) {
        this.totalOrderValue = totalOrderValue;
    }

    public Map<String, Integer> getOrdersByStatus() {
        return ordersByStatus;
    }

    public void setOrdersByStatus(Map<String, Integer> ordersByStatus) {
        this.ordersByStatus = ordersByStatus;
    }

    public Map<String, Integer> getShipmentsByStatus() {
        return shipmentsByStatus;
    }

    public void setShipmentsByStatus(Map<String, Integer> shipmentsByStatus) {
        this.shipmentsByStatus = shipmentsByStatus;
    }
}
