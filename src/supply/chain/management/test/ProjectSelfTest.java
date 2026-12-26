package supply.chain.management.test;

import supply.chain.management.config.DatabaseConfig;
import supply.chain.management.dao.DashboardDAO;
import supply.chain.management.dao.ProductDAO;
import supply.chain.management.dao.UserDAO;
import supply.chain.management.exception.ValidationException;
import supply.chain.management.model.DashboardMetrics;
import supply.chain.management.model.Product;
import supply.chain.management.model.Supplier;
import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;
import supply.chain.management.util.CsvExporter;
import supply.chain.management.util.PasswordUtil;
import supply.chain.management.util.ValidationUtil;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;

/**
 * Unit & optional database integration tests (Chapter 8: Unit, Integration & System Testing).
 * Run without args for offline unit tests; pass --db to run live MySQL verification.
 */
public class ProjectSelfTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Supply Chain Management System - Self Test ===");

        testSeedPasswordHashes();
        testValidationUtil();
        testModelsAndPolymorphism();
        testCsvExporter();

        boolean runDb = args.length > 0 && "--db".equalsIgnoreCase(args[0]);
        if (runDb) {
            testDatabaseIntegration();
        } else {
            System.out.println("[SKIP] Live MySQL integration test (run with --db when MySQL is running)");
        }

        System.out.printf("%nSummary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.err.println("[FAIL] " + name);
        }
    }

    private static void testSeedPasswordHashes() {
        check("Admin seed hash matches",
                PasswordUtil.verifyPassword("admin123", "scm_salt_admin_01",
                        "7138df12dde72e53d0692f962f4a3c10799dbff98ead2d735000f8681dece40c"));
        check("Manager seed hash matches",
                PasswordUtil.verifyPassword("manager123", "scm_salt_mgr_02",
                        "3ce6c1ac241ac2b619ebfc9d3640a4b3ac8c18e726222f48a30926d74f1a3220"));
        check("Supplier seed hash matches",
                PasswordUtil.verifyPassword("supplier123", "scm_salt_sup_03",
                        "335ca02ccc2caf92f9609c353c85757ca402b970f3fe6aa358338d6f5f7ef868"));
        check("Retailer seed hash matches",
                PasswordUtil.verifyPassword("retailer123", "scm_salt_ret_04",
                        "607941b10b3797b93d0793213e98f4f668b8204738c097f2982b50dd37310a85"));
        check("Wrong password rejected",
                !PasswordUtil.verifyPassword("wrong", "scm_salt_admin_01",
                        "7138df12dde72e53d0692f962f4a3c10799dbff98ead2d735000f8681dece40c"));
    }

    private static void testValidationUtil() {
        check("Valid email accepted", ValidationUtil.isValidEmail("john@globalsupplies.com"));
        check("Invalid email rejected", !ValidationUtil.isValidEmail("not-an-email"));
        check("Valid phone accepted", ValidationUtil.isValidPhone("123-456-7890"));
        check("Invalid phone rejected", !ValidationUtil.isValidPhone("abc"));
        check("Positive int parsed", ValidationUtil.parsePositiveInt("42", "Qty") == 42);

        boolean threwNeg = false;
        try {
            ValidationUtil.parseNonNegativeInt("-5", "Qty");
        } catch (ValidationException e) {
            threwNeg = true;
        }
        check("Negative quantity rejected", threwNeg);

        boolean threwDec = false;
        try {
            ValidationUtil.parseNonNegativeDecimal("-1.50", "Cost");
        } catch (ValidationException e) {
            threwDec = true;
        }
        check("Negative cost rejected", threwDec);
    }

    private static void testModelsAndPolymorphism() {
        Supplier s = new Supplier(1, "Global Supplies Inc.", "John Doe", "123-456-7890",
                "john@globalsupplies.com", "New York", new BigDecimal("4.80"), "COMPLIANT");
        s.validate();
        check("Supplier entity type", "Supplier".equals(s.getEntityType()));

        Product p = new Product();
        p.setProductName("Smartwatch Pro");
        p.setSupplierId(1);
        p.setManufacturerId(1);
        p.setCost(new BigDecimal("220.00"));
        p.setQuantity(18);
        p.setReorderLevel(50);
        p.validate();
        check("Product detects low stock", p.isLowStock() && "LOW_STOCK".equals(p.getStockStatus()));
        check("Product inventory value",
                p.calculateInventoryValue().compareTo(new BigDecimal("3960.00")) == 0);
        p.setQuantity(0);
        check("Product detects out of stock", "OUT_OF_STOCK".equals(p.getStockStatus()));
    }

    private static void testCsvExporter() throws Exception {
        File tmp = File.createTempFile("scm_test_", ".csv");
        try {
            CsvExporter.exportRows(
                    List.of("Product", "Notes"),
                    java.util.Collections.singletonList(new String[]{"Phone, X", "Said \"hi\""}),
                    tmp
            );
            String content = Files.readString(tmp.toPath());
            check("CSV escapes commas and quotes",
                    content.contains("\"Phone, X\",\"Said \"\"hi\"\"\""));
        } finally {
            tmp.delete();
        }
    }

    private static void testDatabaseIntegration() {
        StringBuilder err = new StringBuilder();
        boolean connected = DatabaseConfig.testConnection(err);
        check("MySQL connection succeeds (" + err + ")", connected);
        if (!connected) return;

        UserDAO userDAO = new UserDAO();
        Optional<User> admin = userDAO.authenticate("admin", "admin123", UserRole.ADMIN);
        check("Admin login works against DB", admin.isPresent());

        ProductDAO productDAO = new ProductDAO();
        check("Seeded products present", productDAO.findAll(false, null).size() >= 3);

        DashboardMetrics metrics = new DashboardDAO().loadMetrics();
        check("Dashboard metrics computed", metrics.getTotalProducts() > 0 && metrics.getSupplierCount() >= 2);
    }
}
