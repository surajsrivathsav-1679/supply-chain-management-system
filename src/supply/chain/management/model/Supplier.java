package supply.chain.management.model;

import supply.chain.management.exception.ValidationException;

import java.math.BigDecimal;

/**
 * Represents a supplier in the supply chain.
 */
public class Supplier extends SupplyChainEntity {

    private BigDecimal rating = new BigDecimal("4.00");
    private String complianceStatus = "COMPLIANT";

    public Supplier() {
    }

    public Supplier(int id, String name, String contactPerson, String phone,
                    String email, String location, BigDecimal rating, String complianceStatus) {
        super(id, name, contactPerson, phone, email, location);
        if (rating != null) {
            this.rating = rating;
        }
        if (complianceStatus != null && !complianceStatus.isBlank()) {
            this.complianceStatus = complianceStatus;
        }
    }

    @Override
    public String getEntityType() {
        return "Supplier";
    }

    @Override
    public void validate() {
        super.validate();
        if (rating == null) {
            rating = new BigDecimal("4.00");
        }
        if (rating.compareTo(BigDecimal.ZERO) < 0 || rating.compareTo(new BigDecimal("5.00")) > 0) {
            throw new ValidationException("Supplier rating must be between 0.0 and 5.0.");
        }
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public String getComplianceStatus() {
        return complianceStatus;
    }

    public void setComplianceStatus(String complianceStatus) {
        this.complianceStatus = complianceStatus;
    }
}
