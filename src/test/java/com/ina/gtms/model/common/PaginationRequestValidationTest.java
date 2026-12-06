package com.ina.gtms.model.common;

import com.ina.gtms.constants.GTMSCommonTestUtils;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PaginationRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    private PaginationRequest createValidRequest() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(GTMSCommonTestUtils.getApiInContext());
        return request;
    }

    @Test
    void testDefaultValuesAreValid() {
        PaginationRequest request = createValidRequest();
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Default values should be valid: " + violations);
    }

    @Test
    void testValidCustomStringValues() {
        PaginationRequest request = createValidRequest();
        request.setPageNumber("5");
        request.setPageSize("50");
        request.setSortDirection("asc");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Valid string values should produce no violations");
    }

    @Test
    void testIgnorableNullValuesAreValid() {
        PaginationRequest request = createValidRequest();
        request.setPageNumber((String) null);
        request.setPageSize((String) null);
        request.setSortDirection(null);
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Null values should be ignorable and valid");
    }

    @Test
    void testIgnorableEmptyStringValuesAreValid() {
        PaginationRequest request = createValidRequest();
        request.setPageNumber("");
        request.setPageSize("");
        request.setSortDirection("");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Empty string values should be ignorable and valid");
    }

    @Test
    void testInvalidPageNumberWithNegativeValue() {
        PaginationRequest request = createValidRequest();
        request.setPageNumber("-1");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Negative pageNumber should fail validation");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("pageNumber")));
    }

    @Test
    void testInvalidPageNumberWithNonDigits() {
        PaginationRequest request = createValidRequest();
        request.setPageNumber("abc");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Non-digit pageNumber should fail validation");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("pageNumber")));
    }

    @Test
    void testInvalidPageSizeZero() {
        PaginationRequest request = createValidRequest();
        request.setPageSize("0");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "PageSize of 0 should fail validation");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("pageSize")));
    }

    @Test
    void testInvalidPageSizeNegative() {
        PaginationRequest request = createValidRequest();
        request.setPageSize("-10");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Negative pageSize should fail validation");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("pageSize")));
    }

    @Test
    void testInvalidPageSizeNonDigits() {
        PaginationRequest request = createValidRequest();
        request.setPageSize("twenty");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Non-digit pageSize should fail validation");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("pageSize")));
    }

    @Test
    void testInvalidSortDirection() {
        PaginationRequest request = createValidRequest();
        request.setSortDirection("SIDEWAYS");
        Set<ConstraintViolation<PaginationRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Invalid sortDirection should fail validation");
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("sortDirection")));
    }

    @Test
    void testIntegerConstructorsSettersPageDetailsAmazonS3AndMerchantStoresHelpers() {
        // PaginationRequest Integer overloads (null & non-null)
        PaginationRequest pNull = new PaginationRequest((Integer) null, (Integer) null, "updatedTs", "DESC");
        assertNull(pNull.getPageNumber());
        assertNull(pNull.getPageSize());
        PaginationRequest pInt = new PaginationRequest(1, 25, "updatedTs", "ASC");
        assertEquals("1", pInt.getPageNumber());
        assertEquals("25", pInt.getPageSize());
        pInt.setPageNumber((Integer) null);
        pInt.setPageSize((Integer) null);
        assertNull(pInt.getPageNumber());
        assertNull(pInt.getPageSize());

        // PageDetails null branch
        assertNull(PageDetails.fromPage(null));

        // MerchantWithStoresDetails null merchant + non-empty unsorted stores
        assertNull(com.ina.gtms.model.merchant.MerchantWithStoresDetails.from(null, null));
        com.ina.gtms.entity.MerchantDetails m = GTMSCommonTestUtils.getMerchantDetails();
        com.ina.gtms.entity.StoreDetails s1 = GTMSCommonTestUtils.getStoreDetails();
        s1.setUpdatedTs(new java.sql.Timestamp(1000L));
        com.ina.gtms.entity.StoreDetails s2 = GTMSCommonTestUtils.getStoreDetails();
        s2.setUpdatedTs(new java.sql.Timestamp(2000L));
        var withStores = com.ina.gtms.model.merchant.MerchantWithStoresDetails.from(m, java.util.List.of(s1, s2));
        assertEquals(2, withStores.getTotalStores());

        // CheckWhetherDeviceRequestExistRequest branches (null/blank vs populated)
        com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest req =
                new com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest();
        req.setMerchantId("m-id");
        assertEquals("m-id", req.getModuleId());
        assertEquals(com.ina.gtms.enums.ModuleType.MERCHANT, req.getModuleType());
        req.setModuleId("mod-id");
        req.setMerchantId("");
        req.setModuleType(com.ina.gtms.enums.ModuleType.STORE);
        assertEquals("mod-id", req.getModuleId());
        assertEquals("mod-id", req.getMerchantId());
        assertEquals(com.ina.gtms.enums.ModuleType.STORE, req.getModuleType());

        // AmazonS3Utils non-image/non-video & missing root folder in URL
        org.springframework.mock.web.MockMultipartFile pdf =
                new org.springframework.mock.web.MockMultipartFile("f", "doc.pdf", "application/pdf", new byte[]{1});
        assertTrue(com.ina.gtms.aws.utils.AmazonS3Utils.generateFilePathAsKey(pdf, "application/pdf", "root").contains("/files/"));
        assertTrue(com.ina.gtms.aws.utils.AmazonS3Utils.generateFilePathAsKey(pdf, null, "root").contains("/files/"));
        assertEquals("", com.ina.gtms.aws.utils.AmazonS3Utils.generateFilePathAsKeyToDeleteFromS3Bucket("root", "https://other/file"));

        // Bulk response DTOs
        assertNotNull(new com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceResponse());
        assertNotNull(new com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantResponse());
        assertNotNull(new com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerResponse());
    }
}
