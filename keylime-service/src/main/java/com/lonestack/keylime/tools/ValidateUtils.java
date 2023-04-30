package com.lonestack.keylime.tools;

import javax.validation.ConstraintViolation;
import javax.validation.Path;
import javax.validation.Validation;
import javax.validation.Validator;
import java.util.Set;

public class ValidateUtils {

    private static Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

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
