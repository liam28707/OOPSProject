package com.campus.hub.util;

import com.campus.hub.exception.InvalidInputException;
import java.util.regex.Pattern;

/** Static input checks shared by services and forms. */
public final class Validator {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private Validator() {
    }

    public static void requireNonBlank(String value, String field) throws InvalidInputException {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(field, field + " is required");
        }
    }

    public static void requirePositive(int value, String field) throws InvalidInputException {
        if (value <= 0) {
            throw new InvalidInputException(field, field + " must be a positive number");
        }
    }

    public static void requireEmail(String email) throws InvalidInputException {
        requireNonBlank(email, "email");
        if (!EMAIL.matcher(email.trim()).matches()) {
            throw new InvalidInputException("email", email + " is not a valid e-mail address");
        }
    }
}
