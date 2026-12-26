package supply.chain.management.util;

import supply.chain.management.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Input validation helpers enforcing business rules across models and forms.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9+()\\-\\s]{7,20}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return true; // optional unless enforced
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return true; // optional unless enforced
        }
        return PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static String validateEmail(String email, boolean required) {
        String trimmed = email == null ? "" : email.trim();
        if (trimmed.isEmpty()) {
            if (required) {
                throw new ValidationException("Email is required.");
            }
            return "";
        }
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid email format: " + trimmed);
        }
        return trimmed;
    }

    public static String validatePhone(String phone, boolean required) {
        String trimmed = phone == null ? "" : phone.trim();
        if (trimmed.isEmpty()) {
            if (required) {
                throw new ValidationException("Phone number is required.");
            }
            return "";
        }
        if (!PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid phone number (7-20 digits/symbols): " + trimmed);
        }
        return trimmed;
    }

    public static int parseNonNegativeInt(String text, String fieldName) {
        try {
            int val = Integer.parseInt(requireNonBlank(text, fieldName));
            if (val < 0) {
                throw new ValidationException(fieldName + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a whole number.");
        }
    }

    public static int parsePositiveInt(String text, String fieldName) {
        int val = parseNonNegativeInt(text, fieldName);
        if (val <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return val;
    }

    public static BigDecimal parseNonNegativeDecimal(String text, String fieldName) {
        try {
            BigDecimal val = new BigDecimal(requireNonBlank(text, fieldName));
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException(fieldName + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid number.");
        }
    }

    public static LocalDate parseOptionalDate(String text, String fieldName) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(fieldName + " must be in YYYY-MM-DD format.");
        }
    }
}
