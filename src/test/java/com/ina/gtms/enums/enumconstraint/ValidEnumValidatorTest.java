package com.ina.gtms.enums.enumconstraint;

import jakarta.validation.Payload;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;

import static org.junit.jupiter.api.Assertions.*;

class ValidEnumValidatorTest {

    enum SampleEnum {
        FOO, BAR, BAZ
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void testValidEnumValidator() {
        ValidEnumValidator validator = new ValidEnumValidator();
        ValidEnum annotation = new ValidEnum() {
            @Override
            public Class<? extends Annotation> annotationType() {
                return ValidEnum.class;
            }

            @Override
            public String message() {
                return "Invalid enum value";
            }

            @Override
            public Class<?>[] groups() {
                return new Class<?>[0];
            }

            @Override
            public Class<? extends Payload>[] payload() {
                return new Class[0];
            }

            @Override
            public Class<? extends Enum> enumClass() {
                return SampleEnum.class;
            }

            @Override
            public String[] allowed() {
                return new String[]{"FOO", "BAR"};
            }
        };

        validator.initialize(annotation);

        assertTrue(validator.isValid(SampleEnum.FOO, null));
        assertTrue(validator.isValid(SampleEnum.BAR, null));
        assertFalse(validator.isValid(SampleEnum.BAZ, null));
        assertFalse(validator.isValid(null, null));
    }
}
