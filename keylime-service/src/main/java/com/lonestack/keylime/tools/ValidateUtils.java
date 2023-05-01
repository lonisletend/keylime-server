package com.lonestack.keylime.tools;

import jakarta.validation.*;

import java.util.Set;

public class ValidateUtils {

    private final static ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    private final static Validator validator = factory.getValidator();


    public static <T> void validate(final T object, final Class<?>... groups) throws IllegalArgumentException {
        final Set<ConstraintViolation<T>> errors = validator.validate(object, groups);
        if (errors.isEmpty()) {
            return;
        }
        final StringBuilder errorMsg = new StringBuilder();
        for (ConstraintViolation constraintViolation : errors) {
            String message = constraintViolation.getMessage();
            message = (message == null || message.equals("")) ? "参数非法" : constraintViolation.getMessage();
            final Path propertyPath = constraintViolation.getPropertyPath();
            errorMsg.append(propertyPath).append(message).append(";");
        }
        errorMsg.deleteCharAt(errorMsg.length() - 1);
        throw new IllegalArgumentException(errorMsg.toString());
    }

    public static void main(String[] args) {
        validate(new Object());
    }
}
