package supply.chain.management.model;

/**
 * Represents a retailer in the supply chain.
 */
public class Retailer extends SupplyChainEntity {

    public Retailer() {
    }

    public Retailer(int id, String name, String contactPerson,
                    String phone, String email, String storeLocation) {
        super(id, name, contactPerson, phone, email, storeLocation);
    }

    @Override
    public String getEntityType() {
        return "Retailer";
    }
}
