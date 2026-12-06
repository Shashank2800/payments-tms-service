package com.ina.gtms.utils;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.ModelDetails;
import com.ina.gtms.keyauth.model.UserDataRequest;
import com.ina.gtms.model.acquirertnx.AcquirerTnxCreateRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.audit.KeyBeforeAfter;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.ModelDetailsRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static com.ina.gtms.constants.GTMSCommonTestUtils.prepareMockJwtForRoleBasedAccess;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GTMSCommonUtilsTest {

    @Mock
    private GTMSCommonUtils gtmsCommonUtils;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private ModelDetailsRepository modelDetailsRepository;

    @Mock
    private InaPayMessages messages;

    DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

    @Test
    void testFormat(){
        String data = "data";
        String[] args = {"s","a"};
        String result = GTMSCommonUtils.format(data,args);
        Assertions.assertNotNull(result);
    }

    @Test
    void testIsFutureDateAndBeforeValidUpTo(){
        String inputValidUpTo = String.valueOf(LocalDateTime.now().minusDays(1).format(dateFormat));
        boolean flag = GTMSCommonUtils.isFutureDateAndBeforeValidUpTo(inputValidUpTo);
        Assertions.assertTrue(flag);
    }
    @Test
    void testIsFutureDateAndBeforeValidUpToReturnFalse(){
        String inputValidUpTo = String.valueOf(LocalDateTime.now().minusDays(1));
        boolean flag = GTMSCommonUtils.isFutureDateAndBeforeValidUpTo(inputValidUpTo);
        Assertions.assertFalse(flag);
    }

    @Test
    void testValidateValidFromIsAfterTheValidUpToDate(){
        String fromDate = String.valueOf(LocalDateTime.now().plusDays(1).format(dateFormat));
        String toDate = String.valueOf(LocalDateTime.now().plusDays(2).format(dateFormat));
        boolean flag = GTMSCommonUtils.validateValidFromIsAfterTheValidUpToDate(fromDate,toDate);
        Assertions.assertTrue(flag);
    }

    @Test
    void testIsCurrentDateBetween(){
        String fromDate = String.valueOf(LocalDateTime.now().minusDays(1).format(dateFormat));
        String toDate = String.valueOf(LocalDateTime.now().plusDays(1).format(dateFormat));
        boolean flag = GTMSCommonUtils.isCurrentDateBetween(fromDate,toDate);
        Assertions.assertTrue(flag);
    }

    @Test
    void testValidateValidUpTo(){
        String inputValidUpTo = String.valueOf(LocalDateTime.now().minusDays(1).format(dateFormat));
        boolean flag = GTMSCommonUtils.validateValidUpTo(inputValidUpTo);
        Assertions.assertTrue(flag);
    }

    @Test
    void testConvertStringToTimestampAndConvertTimestampToStringAndIsTimestampWithinRange(){
        String inputValidUpTo = String.valueOf(LocalDateTime.now().format(dateFormat));
        Timestamp timestamp = GTMSCommonUtils.convertStringToTimestamp(inputValidUpTo);
        String time = GTMSCommonUtils.convertTimestampToString(timestamp);
        boolean flag = GTMSCommonUtils.isTimestampWithinRange(timestamp,10);
        Assertions.assertTrue(flag);
        Assertions.assertNotNull(time);
        Assertions.assertNotNull(timestamp);
    }

    @Test
    void testGetChangeSet(){
        Changeset changeset = GTMSCommonUtils.getChangeSet(mock(AcquirerTnxCreateRequest.class));
        Changeset changeset2 = GTMSCommonUtils.getChangeSet(mock(AcquirerTnxCreateRequest.class),mock(AcquirerTnxCreateRequest.class));
        Assertions.assertNotNull(changeset);
        Assertions.assertNotNull(changeset2);
    }

    @Test
    void testGetChangeSetWithNull(){
        Changeset changeset = GTMSCommonUtils.getChangeSet(null);
        Changeset changeset2 = GTMSCommonUtils.getChangeSet(mock(AcquirerTnxCreateRequest.class),null);
        Assertions.assertNotNull(changeset);
        Assertions.assertNotNull(changeset2);
    }

    @Test
    void testCreateRemovedKeyValue() throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        Method prepareCreateRemovedKeyValue = GTMSCommonUtils.class.getDeclaredMethod("createRemovedKeyValue",String.class,Object.class);
        prepareCreateRemovedKeyValue.setAccessible(true);
        KeyBeforeAfter keyBeforeAfter = (KeyBeforeAfter) prepareCreateRemovedKeyValue.invoke(null,"name","myName");
        Assertions.assertNotNull(keyBeforeAfter);
    }

    @Test
    void testGetRandomNumber(){
        Long number = GTMSCommonUtils.getRandomNumber();
        Assertions.assertNotNull(number);
    }

    @Test
    void testBuildApiOutContext(){
        ApiOutContext apiOutContext = GTMSCommonUtils.buildApiOutContext("test-id", "400", "test message");
        Assertions.assertNotNull(apiOutContext);
    }

    private void prepareMockMerchantJwt(UUID merchantId, String username) {
        ReflectionTestUtils.setField(GTMSCommonUtils.class, "clientReference", "test-client");
        Jwt mockJwt = mock(Jwt.class);
        when(mockJwt.getClaims()).thenReturn(Map.of(
                "sid", "12345",
                "preferred_username", username,
                "mid", merchantId.toString()
        ));
        when(mockJwt.getClaimAsMap("resource_access")).thenReturn(Map.of(
                "test-client", Map.of("roles", List.of(MERCHANT))
        ));
        Authentication mockAuth = mock(Authentication.class);
        when(mockAuth.getPrincipal()).thenReturn(mockJwt);
        SecurityContext mockSecurityContext = mock(SecurityContext.class);
        when(mockSecurityContext.getAuthentication()).thenReturn(mockAuth);
        SecurityContextHolder.setContext(mockSecurityContext);
    }

    @Test
    void testCheckAndValidateIfUserIsMerchantSuccess() {
        prepareMockJwtForRoleBasedAccess();
        Assertions.assertDoesNotThrow(() ->
                GTMSCommonUtils.checkAndValidateIfUserIsMerchant(UUID.randomUUID(), getApiInContext(), merchantDetailsRepository, messages));
    }

    @Test
    @SuppressWarnings("java:S5778")
    void testCheckAndValidateIfUserIsMerchantAccessDenied() {
        UUID merchantId = UUID.randomUUID();
        UUID differentMid = UUID.randomUUID();
        String username = "merchant-user";
        prepareMockMerchantJwt(merchantId, username);
        MerchantDetails merchantDetails = MerchantDetails.builder()
                .id(merchantId)
                .name(username)
                .build();
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false))
                .thenReturn(Optional.of(merchantDetails));

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> GTMSCommonUtils.checkAndValidateIfUserIsMerchant(differentMid, getApiInContext(), merchantDetailsRepository, messages));
        Assertions.assertEquals(ACCESS_DENIED, exception.getCode());
    }

    @Test
    void testFetchMerchantRelatedModelDetailsList() {
        UUID merchantId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();
        MerchantDetails merchantDetails = MerchantDetails.builder().id(merchantId).build();
        DeviceDetails device = DeviceDetails.builder().id(UUID.randomUUID()).modelId(modelId).isDeleted(false).build();
        ModelDetails model = ModelDetails.builder().id(modelId).isDeleted(false).build();

        when(deviceDetailsRepository.findAllByMerchantId(merchantId))
                .thenReturn(Optional.of(List.of(device)));
        when(modelDetailsRepository.findAllByIsDeletedFalse())
                .thenReturn(Optional.of(List.of(model)));

        List<ModelDetails> result = GTMSCommonUtils.fetchMerchantRelatedModelDetailsList(merchantDetails, deviceDetailsRepository, modelDetailsRepository);
        Assertions.assertNotNull(result);
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(modelId, result.getFirst().getId());
    }

    @Test
    void testFetchMerchantDetailsIfUserIsNotMerchantReturnsNull() {
        prepareMockJwtForRoleBasedAccess();
        ApiInContext apiInContext = getApiInContext();
        MerchantDetails result = GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant(apiInContext, merchantDetailsRepository, messages);
        Assertions.assertNull(result);
    }

    @Test
    void testFetchMerchantDetailsIfUserIsMerchantSuccess() {
        UUID merchantId = UUID.randomUUID();
        String username = "merchant-user";
        prepareMockMerchantJwt(merchantId, username);
        MerchantDetails merchantDetails = MerchantDetails.builder()
                .id(merchantId)
                .name(username)
                .build();
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false))
                .thenReturn(Optional.of(merchantDetails));

        MerchantDetails result = GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant(getApiInContext(), merchantDetailsRepository, messages);
        Assertions.assertNotNull(result);
        Assertions.assertEquals(merchantId, result.getId());
    }

    @Test
    void testPrepareUserDataRequestList() {
        UUID merchantId = UUID.randomUUID();
        MerchantDetails merchantDetails = MerchantDetails.builder()
                .id(merchantId)
                .name("test-merchant")
                .email("merchant@test.com")
                .build();

        List<UserDataRequest> result = GTMSCommonUtils.prepareUserDataRequestList(List.of(merchantDetails));
        Assertions.assertNotNull(result);
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("test-merchant", result.getFirst().getUsername());
        Assertions.assertEquals(merchantId.toString(), result.getFirst().getMid());
        Assertions.assertEquals("merchant@test.com", result.getFirst().getEmail());
        Assertions.assertFalse(result.getFirst().isOtp());
    }

    @Test
    void testGetUserIdNameMerchantIdAndRolesEdgeCases() {
        Object originalAuthz = ReflectionTestUtils.getField(GTMSCommonUtils.class, "dynamicAuthorizationService");
        try {
            ReflectionTestUtils.setField(GTMSCommonUtils.class, "dynamicAuthorizationService", null);
            ReflectionTestUtils.setField(GTMSCommonUtils.class, "clientReference", "test-client");

            SecurityContext ctx = mock(SecurityContext.class);
            SecurityContextHolder.setContext(ctx);
            when(ctx.getAuthentication()).thenReturn(null);
            Assertions.assertNull(GTMSCommonUtils.getUserId());
            Assertions.assertNull(GTMSCommonUtils.getUserName());
            Assertions.assertNull(GTMSCommonUtils.getMerchantId());
            Assertions.assertTrue(GTMSCommonUtils.getUserRoles().isEmpty());

            // Non-Jwt principal
            Authentication nonJwtAuth = mock(Authentication.class);
            when(ctx.getAuthentication()).thenReturn(nonJwtAuth);
            when(nonJwtAuth.getPrincipal()).thenReturn("anonymousUser");
            Assertions.assertNull(GTMSCommonUtils.getUserId());
            Assertions.assertNull(GTMSCommonUtils.getUserName());
            Assertions.assertNull(GTMSCommonUtils.getMerchantId());
            Assertions.assertTrue(GTMSCommonUtils.getUserRoles().isEmpty());

            // Jwt with null claims / missing resource_access map / non-collection roles
            Jwt emptyJwt = mock(Jwt.class);
            when(nonJwtAuth.getPrincipal()).thenReturn(emptyJwt);
            when(emptyJwt.getClaims()).thenReturn(Map.of());
            when(emptyJwt.getClaimAsMap("resource_access")).thenReturn(Map.of());
            Assertions.assertNull(GTMSCommonUtils.getUserId());
            Assertions.assertNull(GTMSCommonUtils.getUserName());
            Assertions.assertNull(GTMSCommonUtils.getMerchantId());
            Assertions.assertTrue(GTMSCommonUtils.getUserRoles().isEmpty());

            when(emptyJwt.getClaims()).thenReturn(Map.of("sid", "sid-1", "preferred_username", "uname", "mid", "mid-1"));
            when(emptyJwt.getClaimAsMap("resource_access")).thenReturn(Map.of("test-client", Map.of("roles", "not-a-collection")));
            Assertions.assertEquals("sid-1", GTMSCommonUtils.getUserId());
            Assertions.assertEquals("uname", GTMSCommonUtils.getUserName());
            Assertions.assertEquals("mid-1", GTMSCommonUtils.getMerchantId());
            Assertions.assertTrue(GTMSCommonUtils.getUserRoles().isEmpty());

            // DynamicAuthorizationService branches (success, empty fallback, exception fallback)
            com.ina.gtms.security.authz.service.DynamicAuthorizationService dynSvc =
                    mock(com.ina.gtms.security.authz.service.DynamicAuthorizationService.class);
            ReflectionTestUtils.setField(GTMSCommonUtils.class, "dynamicAuthorizationService", dynSvc);
            when(dynSvc.getUserRoles()).thenReturn(List.of("TMS_ADMIN"));
            Assertions.assertEquals(List.of("TMS_ADMIN"), GTMSCommonUtils.getUserRoles());

            when(dynSvc.getUserRoles()).thenReturn(List.of());
            Assertions.assertTrue(GTMSCommonUtils.getUserRoles().isEmpty());

            when(dynSvc.getUserRoles()).thenThrow(new RuntimeException("authz error"));
            Assertions.assertTrue(GTMSCommonUtils.getUserRoles().isEmpty());
        } finally {
            ReflectionTestUtils.setField(GTMSCommonUtils.class, "dynamicAuthorizationService", originalAuthz);
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void testExtractBearerTokenSuccessAndFailureBranches() {
        SecurityContext ctx = mock(SecurityContext.class);
        SecurityContextHolder.setContext(ctx);
        try {
            Jwt jwt = mock(Jwt.class);
            when(jwt.getTokenValue()).thenReturn("abc.def.ghi");
            org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwtAuthToken =
                    new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(jwt);
            when(ctx.getAuthentication()).thenReturn(jwtAuthToken);
            Assertions.assertEquals("Bearer abc.def.ghi", GTMSCommonUtils.extractBearerToken());

            when(ctx.getAuthentication()).thenReturn(mock(Authentication.class));
            Assertions.assertThrows(IllegalStateException.class, GTMSCommonUtils::extractBearerToken);

            when(ctx.getAuthentication()).thenReturn(null);
            IllegalStateException nullAuthEx = Assertions.assertThrows(IllegalStateException.class, GTMSCommonUtils::extractBearerToken);
            Assertions.assertTrue(nullAuthEx.getMessage().contains("null"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void testIsFutureDateAndGetChangeSetBranches() {
        String future = LocalDateTime.now().plusDays(1).format(dateFormat);
        String past = LocalDateTime.now().minusDays(1).format(dateFormat);
        Assertions.assertTrue(GTMSCommonUtils.isFutureDate(future));
        Assertions.assertFalse(GTMSCommonUtils.isFutureDate(past));
        Assertions.assertFalse(GTMSCommonUtils.isFutureDate("not-a-date"));

        // Exercise mapToKeyValueSet, processAdditions, processRemovals, processChanges with non-empty values
        Map<String, Object> before = Map.of("k1", "v1", "k2", "old", "emptyVal", "");
        Map<String, Object> after = Map.of("k2", "new", "k3", "added", "emptyAdded", "");
        Changeset csSingle = GTMSCommonUtils.getChangeSet(before);
        Assertions.assertFalse(csSingle.getAdded().isEmpty());

        Changeset csDiff = GTMSCommonUtils.getChangeSet(before, after);
        Assertions.assertFalse(csDiff.getAdded().isEmpty());
        Assertions.assertFalse(csDiff.getRemoved().isEmpty());
        Assertions.assertFalse(csDiff.getChanged().isEmpty());
    }

    @Test
    void testValidateBulkIdsAndSerialNumbersDuplicatesAndConstraintHelper() {
        com.ina.gtms.model.schedule.BulkIdsInfo id1 = new com.ina.gtms.model.schedule.BulkIdsInfo();
        id1.setId(UUID.randomUUID().toString());
        com.ina.gtms.model.schedule.BulkIdsInfo id2 = new com.ina.gtms.model.schedule.BulkIdsInfo();
        id2.setId(id1.getId());
        com.ina.gtms.model.schedule.BulkIdsInfo id3 = new com.ina.gtms.model.schedule.BulkIdsInfo();
        id3.setId("not-a-uuid");
        List<com.ina.gtms.model.schedule.BulkIdsInfo> idsRes = GTMSCommonUtils.validateBulkIdsInfo(List.of(id1, id2, id3));
        Assertions.assertTrue(idsRes.get(1).getFailedReason().contains("Duplicate id"));
        Assertions.assertFalse(idsRes.get(2).getFailedReason().isBlank());

        com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo sn1 = new com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo();
        sn1.setSerialNumber("100001");
        com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo sn2 = new com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo();
        sn2.setSerialNumber("100001");
        com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo sn3 = new com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo();
        sn3.setSerialNumber("ABC");
        List<com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo> snRes = GTMSCommonUtils.validateSerialNumbersInfo(List.of(sn1, sn2, sn3));
        Assertions.assertTrue(snRes.get(1).getFailedReason().contains("Duplicate serial number"));
        Assertions.assertTrue(snRes.get(2).getFailedReason().contains("digits"));

        Assertions.assertDoesNotThrow(() -> GTMSCommonUtils.applyConstraintValidations(null, (a, b) -> {}));
        Assertions.assertDoesNotThrow(() -> GTMSCommonUtils.applyConstraintValidations(List.of(), (a, b) -> {}));
    }

    @Test
    void testFileHelpersAndConvertFilesDataAndHowManyFilesAllowed() throws Exception {
        com.ina.gtms.aws.service.AmazonS3Service s3Service = mock(com.ina.gtms.aws.service.AmazonS3Service.class);
        org.springframework.web.multipart.MultipartFile imgFile =
                new org.springframework.mock.web.MockMultipartFile("file", "logo.png", "image/png", "img-data".getBytes(StandardCharsets.UTF_8));
        when(s3Service.uploadFileAndGetUrl(any(), anyString())).thenReturn("https://s3/logo.png");

        List<String> filesJson = GTMSCommonUtils.getListOfFilesData(s3Service, "PACKAGE/app", List.of(imgFile), "ref-1", messages);
        Assertions.assertEquals(1, filesJson.size());

        List<String> imageFolderJson = GTMSCommonUtils.getListOfFilesData(s3Service, "PROMO", List.of(imgFile), "ref-1", messages);
        Assertions.assertEquals(1, imageFolderJson.size());

        org.springframework.web.multipart.MultipartFile txtFile =
                new org.springframework.mock.web.MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        Assertions.assertThrows(com.ina.gtms.exception.CommonFileUploadException.class,
                () -> GTMSCommonUtils.getListOfFilesData(s3Service, "PROMO", List.of(txtFile), "ref-1", messages));

        Assertions.assertThrows(com.ina.gtms.exception.CommonFileUploadException.class,
                () -> GTMSCommonUtils.convertListOfFilesDataToFilesDataListObject(List.of("{bad-json"), "ref-1"));

        Assertions.assertEquals("", GTMSCommonUtils.getFileExtensionType(null));
        Assertions.assertEquals("", GTMSCommonUtils.getFileExtensionType("noext"));
        Assertions.assertEquals("png", GTMSCommonUtils.getFileExtensionType("photo.png"));

        Assertions.assertEquals(1, GTMSCommonUtils.checkHowManyFilesAllowed(com.ina.gtms.model.schedulepackagefiles.FileType.DASHBOARD_VIDEO));
        Assertions.assertEquals(100, GTMSCommonUtils.checkHowManyFilesAllowed(com.ina.gtms.model.schedulepackagefiles.FileType.PACKAGE));

        String sha = GTMSCommonUtils.computeAndGetSha256(new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8)));
        Assertions.assertEquals(64, sha.length());
    }

    @Test
    void testFetchMerchantDetailsErrorPaths() {
        try {
            ReflectionTestUtils.setField(GTMSCommonUtils.class, "dynamicAuthorizationService", null);
            ReflectionTestUtils.setField(GTMSCommonUtils.class, "clientReference", "test-client");

            // Invalid UUID in mid claim
            Jwt badMidJwt = mock(Jwt.class);
            when(badMidJwt.getClaims()).thenReturn(Map.of("mid", "not-a-uuid", "preferred_username", "u1"));
            when(badMidJwt.getClaimAsMap("resource_access")).thenReturn(Map.of("test-client", Map.of("roles", List.of(MERCHANT))));
            Authentication auth = mock(Authentication.class);
            when(auth.getPrincipal()).thenReturn(badMidJwt);
            SecurityContext ctx = mock(SecurityContext.class);
            when(ctx.getAuthentication()).thenReturn(auth);
            SecurityContextHolder.setContext(ctx);

            ApiInContext apiInContext = getApiInContext();
            CommonValidationException uuidEx = Assertions.assertThrows(CommonValidationException.class,
                    () -> GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant(apiInContext, merchantDetailsRepository, messages));
            Assertions.assertEquals(WRONG_UUID, uuidEx.getCode());

            // Valid UUID but merchant not found in DB
            UUID merchantId = UUID.randomUUID();
            prepareMockMerchantJwt(merchantId, "merchant-user");
            when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.empty());
            CommonValidationException notFoundEx = Assertions.assertThrows(CommonValidationException.class,
                    () -> GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant(apiInContext, merchantDetailsRepository, messages));
            Assertions.assertEquals(INVALID_MERCHANT_ID, notFoundEx.getCode());

            // Merchant name does not match token preferred_username
            MerchantDetails mismatch = MerchantDetails.builder().id(merchantId).name("other-merchant").build();
            when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(mismatch));
            CommonValidationException tokenMismatchEx = Assertions.assertThrows(CommonValidationException.class,
                    () -> GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant(apiInContext, merchantDetailsRepository, messages));
            Assertions.assertEquals(INVALID_MERCHANT_TOKEN, tokenMismatchEx.getCode());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void testAdditionalBranchCoverageForUtils() throws Exception {
        // copyProperties(target, source, ignoreProp)
        MerchantDetails src = MerchantDetails.builder().name("M1").email("m1@test.com").build();
        MerchantDetails dst = new MerchantDetails();
        MerchantDetails copied = GTMSCommonUtils.copyProperties(dst, src, "email");
        Assertions.assertEquals("M1", copied.getName());
        Assertions.assertNull(copied.getEmail());

        // validateValidFromIsAfterTheValidUpToDate false branch
        String d1 = LocalDateTime.now().plusDays(2).format(dateFormat);
        String d2 = LocalDateTime.now().plusDays(1).format(dateFormat);
        Assertions.assertFalse(GTMSCommonUtils.validateValidFromIsAfterTheValidUpToDate(d1, d2));

        // getChangeSet(null, after) & processChanges shouldAdd / shouldRemove with empty/non-empty values
        Map<String, Object> beforeMap = new java.util.HashMap<>();
        beforeMap.put("a", "");
        beforeMap.put("b", "oldVal");
        Map<String, Object> afterMap = new java.util.HashMap<>();
        afterMap.put("a", "newVal");
        afterMap.put("b", "");
        Changeset nullBeforeCs = GTMSCommonUtils.getChangeSet(null, afterMap);
        Assertions.assertFalse(nullBeforeCs.getAdded().isEmpty());
        Changeset diffCs = GTMSCommonUtils.getChangeSet(beforeMap, afterMap);
        Assertions.assertEquals(2, diffCs.getChanged().size());

        // validateDates with ACTIVE status & past validFrom, future validUpTo
        String pastFrom = LocalDateTime.now().minusDays(2).format(dateFormat);
        String futureTo = LocalDateTime.now().plusDays(2).format(dateFormat);
        Assertions.assertDoesNotThrow(() -> GTMSCommonUtils.validateDates("ACTIVE", pastFrom, futureTo, getApiInContext(), messages));

        // checkWhetherFilesAreDuplicate true and false branches
        org.springframework.web.multipart.MultipartFile f1 =
                new org.springframework.mock.web.MockMultipartFile("file", "app.apk", "application/octet-stream", new byte[]{1});
        Assertions.assertTrue(GTMSCommonUtils.checkWhetherFilesAreDuplicate(List.of(f1), List.of("https://s3/app.apk")));
        Assertions.assertFalse(GTMSCommonUtils.checkWhetherFilesAreDuplicate(List.of(f1), List.of("https://s3/other.apk")));

        // getListOfFilesData with FIRMWARE folder
        com.ina.gtms.aws.service.AmazonS3Service s3 = mock(com.ina.gtms.aws.service.AmazonS3Service.class);
        when(s3.uploadFileAndGetUrl(any(), anyString())).thenReturn("https://s3/fw.bin");
        Assertions.assertEquals(1, GTMSCommonUtils.getListOfFilesData(s3, "FIRMWARE/bin", List.of(f1), "ref-2", messages).size());

        // fetchMerchantRelatedModelDetailsList filtering deleted device
        UUID mid = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();
        MerchantDetails md = MerchantDetails.builder().id(mid).build();
        DeviceDetails activeDev = DeviceDetails.builder().id(UUID.randomUUID()).modelId(modelId).isDeleted(false).build();
        DeviceDetails deletedDev = DeviceDetails.builder().id(UUID.randomUUID()).modelId(UUID.randomUUID()).isDeleted(true).build();
        ModelDetails model = ModelDetails.builder().id(modelId).isDeleted(false).build();
        when(deviceDetailsRepository.findAllByMerchantId(mid)).thenReturn(Optional.of(List.of(activeDev, deletedDev)));
        when(modelDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of(model)));
        Assertions.assertEquals(1, GTMSCommonUtils.fetchMerchantRelatedModelDetailsList(md, deviceDetailsRepository, modelDetailsRepository).size());
    }

}
