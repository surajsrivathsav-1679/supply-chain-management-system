package supply.chain.management.model;

/**
 * Roles supported by role-based access control (RBAC).
 */
public enum UserRole {
    ADMIN("Administrator", "Full system access, users, analytics & all operations"),
    MANAGER("Manager", "Manage inventory, partners, orders, shipments & reports"),
    SUPPLIER("Supplier", "Manage supplied products, fulfill orders & track dispatches"),
    RETAILER("Retailer", "Browse catalog, place orders & track deliveries");

    private final String displayName;
    private final String description;

    UserRole(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
