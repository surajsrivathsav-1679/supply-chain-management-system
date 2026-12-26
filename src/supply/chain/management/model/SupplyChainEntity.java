package supply.chain.management.model;

import supply.chain.management.util.ValidationUtil;

/**
 * Abstract base class for supply chain business partners (Supplier, Manufacturer, Retailer).
 * Demonstrates inheritance, encapsulation, and abstraction as highlighted in the project report.
 */
public abstract class SupplyChainEntity {

    private int id;
    private String name;
    private String contactPerson;
    private String phone;
    private String email;
    private String location;

    protected SupplyChainEntity() {
    }

    protected SupplyChainEntity(int id, String name, String contactPerson,
                                  String phone, String email, String location) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.location = location;
    }

    public abstract String getEntityType();

    public void validate() {
        this.name = ValidationUtil.requireNonBlank(this.name, getEntityType() + " name");
        this.email = ValidationUtil.validateEmail(this.email, false);
        this.phone = ValidationUtil.validatePhone(this.phone, false);
        this.contactPerson = this.contactPerson == null ? "" : this.contactPerson.trim();
        this.location = this.location == null ? "" : this.location.trim();
    }

    public boolean isValidEmail() {
        return ValidationUtil.isValidEmail(this.email);
    }

    public boolean isValidPhone() {
        return ValidationUtil.isValidPhone(this.phone);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    @Override
    public String toString() {
        return id > 0 ? name + " (#" + id + ")" : (name == null ? "" : name);
    }
}
