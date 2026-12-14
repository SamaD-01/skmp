package com.samad.skillMapr_api.auth;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = PasswordMatchValidator.PasswordMatchValidatorImpl.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface PasswordMatchValidator {
    String message() default "Les mots de passe ne correspondent pas";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class PasswordMatchValidatorImpl implements ConstraintValidator<PasswordMatchValidator, RegisterRequest> {
        @Override
        public boolean isValid(RegisterRequest request, ConstraintValidatorContext context) {
            if (request == null) return true;
            
            boolean isValid = request.getPassword() != null && 
                             request.getPassword().equals(request.getConfirmPassword());
            
            if (!isValid) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("Les mots de passe ne correspondent pas")
                       .addPropertyNode("confirmPassword")
                       .addConstraintViolation();
            }
            
            return isValid;
        }
    }
}
