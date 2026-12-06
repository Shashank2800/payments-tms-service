package com.ina.gtms.enums.enumconstraint;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Set;

public class ValidEnumValidator implements ConstraintValidator<ValidEnum, Enum<?>> {
    private Set<String> allowedEnums;

    @Override
    public void initialize(ValidEnum annotation) {
        allowedEnums = Set.of(annotation.allowed());
    }

    @Override
    public boolean isValid(Enum<?> value, ConstraintValidatorContext constraintValidatorContext) {
        if (value == null) return false;
        return allowedEnums.contains(value.name());
    }
}

