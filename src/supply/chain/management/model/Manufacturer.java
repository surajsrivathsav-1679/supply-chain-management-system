package supply.chain.management.model;

/**
 * Represents a manufacturer in the supply chain.
 */
public class Manufacturer extends SupplyChainEntity {

    public Manufacturer() {
    }

    public Manufacturer(int id, String name, String contactPerson,
                        String phone, String email, String factoryLocation) {
        super(id, name, contactPerson, phone, email, factoryLocation);
    }

    @Override
    public String getEntityType() {
        return "Manufacturer";
    }
}
