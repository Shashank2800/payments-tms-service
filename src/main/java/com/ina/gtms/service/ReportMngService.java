package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.enums.TerminalOnlineStatus;
import com.ina.gtms.model.audit.KeyBeforeAfter;
import com.ina.gtms.model.reports.*;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ModelDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.HeartBeatDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.gtms.utils.CommonOverview;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.gtms.utils.PaginationUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE;
import static com.ina.gtms.utils.GTMSCommonUtils.*;
import static java.util.Objects.isNull;

@Service
public class ReportMngService extends CommonValidator<ReportRequest> {

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final ModelDetailsRepository modelDetailsRepository;

    private final HeartBeatDetailsRepository heartBeatDetailsRepository;

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    @Value("${config.heartbeat-interval}")
    private Integer heartBeatInterval;

    @Value("${config.report.overview-no-of-days}")
    private Integer overviewNumberOfDays;

    public static final String LAST_DAY = "last_day";
    public static final String LAST_WEEK = "last_week";
    public static final String LAST_MONTH = "last_month";
    public static final String LAST_YEAR = "last_year";
    public static final String REPORT_AVERAGE = "average";
    public static final String REPORT_SUM = "sum";

    @Autowired
    protected ReportMngService(InaPayMessages messages, DeviceDetailsRepository deviceDetailsRepository, StoreDetailsRepository storeDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, ModelDetailsRepository modelDetailsRepository, HeartBeatDetailsRepository heartBeatDetailsRepository, ScheduledParameterDetailsRepository scheduledParameterDetailsRepository, AuditDetailsRepository auditDetailsRepository) {
        super(messages);
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.modelDetailsRepository = modelDetailsRepository;
        this.heartBeatDetailsRepository = heartBeatDetailsRepository;
        this.scheduledParameterDetailsRepository = scheduledParameterDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
    }

    public ReportResponse getReportHeartBeatHistoryList(GetDeviceHeartBeatHistoryReportRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();

        List<DeviceDetails> activeDevices = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<DeviceDetails> pagedDevices = PaginationUtil.paginateList(activeDevices, pageable);

        Pageable hbPageable = PageRequest.of(0, 20);

        Map<UUID,List<HeartBeatDetails>> allDevicesLatestHeartBeats = pagedDevices.getContent()
                .stream()
                .collect(Collectors.toMap(
                        DeviceDetails::getId,
                        deviceDetails ->
                                heartBeatDetailsRepository
                                        .findRecentHeartBeatBySerialNumber(deviceDetails.getSerialNumber(), hbPageable)
                                        .getContent(),
                        (v1, v2) -> v1,
                        LinkedHashMap::new
                ));

        PageDetails pageDetails = PageDetails.fromPage(pagedDevices);
        return getReportResponse(request.getApiInContext(), allDevicesLatestHeartBeats, messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ReportResponse getHeartBeatHistoryReportBasedOnSerialNumber(GetReportBySerialNumberRequest request){
        evaluate(request.getApiInContext());
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(request.getSerialNumber(), Boolean.FALSE);
        if(isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<HeartBeatDetails> heartBeatDetailsPage = heartBeatDetailsRepository
                .findRecentHeartBeatBySerialNumber(deviceDetails.getSerialNumber(), pageable);
        List<HeartBeatDetails> heartBeatDetailsList = heartBeatDetailsPage.getContent();
        PageDetails pageDetails = PageDetails.fromPage(heartBeatDetailsPage);
        return getReportResponse(request.getApiInContext(), heartBeatDetailsList, messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    private ReportResponse getReportResponse(ApiInContext apiInContext, Object response, String message) {
        return getReportResponse(apiInContext, response, message, null);
    }

    private ReportResponse getReportResponse(ApiInContext apiInContext, Object response, String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(apiInContext.getInputRefId());
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ReportResponse reportResponse = new ReportResponse();
        reportResponse.setApiOutContext(apiOutContext);
        reportResponse.setOutputData(response);
        reportResponse.setPageDetails(pageDetails);
        return reportResponse;
    }

    public ReportResponse getDeviceConnectionReport(GetDeviceConnectionReportRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();

        List<DeviceDetails> activeDevices = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<DeviceDetails> pagedDevices = PaginationUtil.paginateList(activeDevices, pageable);

        List<DeviceConnectionReportInfo> connectionReportInfos = pagedDevices.getContent()
                .stream()
                .map(details -> {
                    merchantDetailsRepository.findByIdAndIsDeleted(details.getMerchantId(), false)
                            .ifPresent(merchantDetails -> details.setMerchantName(merchantDetails.getName()));
                    storeDetailsRepository.findByIdAndIsDeleted(details.getStoreId(), false)
                            .ifPresent(storeDetails -> {
                                details.setStoreName(storeDetails.getName());
                                heartBeatInterval = storeDetails.getHeartBeatTimeInterval();
                            });

                    return details;
                }).map(details -> {
                    DeviceConnectionReportInfo info = GTMSCommonUtils.copyProperties(DeviceConnectionReportInfo.class, details);

                    Pageable hbPageable = PageRequest.of(0, 1);
                    Page<HeartBeatDetails> latestPageHB = heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(info.getSerialNumber(), hbPageable);
                    List<HeartBeatDetails> latestPageHBContent = latestPageHB.getContent();
                    HeartBeatDetails latestHB = latestPageHBContent
                            .stream().findFirst()
                            .orElse(null);

                    if(null != latestHB) {
                        Boolean inRange = GTMSCommonUtils.isTimestampWithinRange(latestHB.getCreatedTs(), heartBeatInterval);
                        info.setLastConnectedTime(latestHB.getCreatedTs());
                        if (Boolean.TRUE.equals(inRange))
                            info.setOnlineStatus(TerminalOnlineStatus.ONLINE);
                        else
                            info.setOnlineStatus(TerminalOnlineStatus.OFFLINE);
                    }
                    return info;
                }).toList();

        PageDetails pageDetails = PageDetails.fromPage(pagedDevices);
        return getReportResponse(request.getApiInContext(), connectionReportInfos, messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ReportResponse getDeviceSearchReport(GetDeviceSearchReportRequest request) {

        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();

        List<DeviceDetails> activeDevices = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList()
                .reversed();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<DeviceDetails> pagedDevices = PaginationUtil.paginateList(activeDevices, pageable);

        List<DeviceSearchReportInfo> connectionReportInfos = pagedDevices.getContent()
                .stream()
                .map(details -> {
                    merchantDetailsRepository.findByIdAndIsDeleted(details.getMerchantId(), false)
                            .ifPresent(merchantDetails -> details.setMerchantName(merchantDetails.getName()));

                    storeDetailsRepository.findByIdAndIsDeleted(details.getStoreId(), false)
                            .ifPresent(storeDetails -> {
                                details.setStoreName(storeDetails.getName());
                                heartBeatInterval = storeDetails.getHeartBeatTimeInterval();
                            });

                    return details;
                }).map(details -> {
                    DeviceSearchReportInfo info = GTMSCommonUtils.copyProperties(DeviceSearchReportInfo.class, details);
                    Pageable hbPageable = PageRequest.of(0, 1);
                    Page<HeartBeatDetails> latestPageHB = heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(info.getSerialNumber(), hbPageable);
                    List<HeartBeatDetails> latestPageHBContent = latestPageHB.getContent();
                    HeartBeatDetails latestHB = latestPageHBContent
                            .stream().findFirst()
                            .orElse(null);

                    if(null != latestHB) {
                        Boolean inRange = GTMSCommonUtils.isTimestampWithinRange(latestHB.getCreatedTs(), heartBeatInterval);
                        info.setLastConnectedTime(latestHB.getUpdatedTs());
                        info.setBatteryStatus(latestHB.getBatteryStatus());
                        info.setOsVersion(latestHB.getOsVersion());
                        if (Boolean.TRUE.equals(inRange))
                            info.setOnlineStatus(TerminalOnlineStatus.ONLINE);
                        else
                            info.setOnlineStatus(TerminalOnlineStatus.OFFLINE);
                    }
                    return info;
                }).toList();

        PageDetails pageDetails = PageDetails.fromPage(pagedDevices);
        return getReportResponse(request.getApiInContext(), connectionReportInfos, messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ReportResponse getDeviceOverview(GetDeviceOverviewRequest request) {
        evaluate(request.getApiInContext());
        ReportInfo reportInfo = request.getReportInfo();
        validateDates(reportInfo,request.getApiInContext());
        Timestamp fromDate = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidFrom());
        Timestamp toDate = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidUpTo());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();

        List<DeviceOverviewInfo> overviewInfoList = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .map(details -> prepareOverview(details, fromDate, toDate))
                .filter(deviceOverviewInfo -> deviceOverviewInfo.getOnlineStatus() != null)
                .toList()
                .reversed();

        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();

        List<DeviceOverviewInfo> processedOverviewList = StringUtils.isNotBlank(request.getReportInfo().getSortBy())
                ? overviewInfoList.stream().map(deviceOverviewInfo -> sortedBy(deviceOverviewInfo, reportRequest)).toList()
                : overviewInfoList;

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<DeviceOverviewInfo> pagedOverview = PaginationUtil.paginateList(processedOverviewList, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedOverview);

        return getReportResponse(request.getApiInContext(),
                pagedOverview.getContent(),
                messages.get(AppErrorConstants.SUCCESS_CODE),
                pageDetails);
    }

    public void validateDates(ReportInfo reportInfo,ApiInContext apiInContext)
    {
        String validFrom = reportInfo.getValidFrom();
        String validUpTo = reportInfo.getValidUpTo();
        if(!StringUtils.isNotBlank(validFrom) && !StringUtils.isNotBlank(validUpTo)) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime start = switch (reportInfo.getSortBy()) {
                case LAST_DAY   -> now.minusDays(1);
                case LAST_WEEK  -> now.minusWeeks(1);
                case LAST_MONTH -> now.minusMonths(1);
                case LAST_YEAR  -> now.minusYears(1);
                default         -> throw new CommonValidationException(apiInContext.getInputRefId(),
                        REPORT_INVALID_SORT_BY_VALUE, messages.get(REPORT_INVALID_SORT_BY_VALUE), new Throwable());
            };
            validFrom = start.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"));
            reportInfo.setValidFrom(validFrom);
            validUpTo = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"));
            reportInfo.setValidUpTo(validUpTo);
        }
        if(validFrom.equals(validUpTo)) {
            throw new CommonValidationException(apiInContext.getInputRefId(),
                    INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, messages.get(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES), new Throwable());
        }
        else if( !GTMSCommonUtils.validateValidFromIsAfterTheValidUpToDate(validFrom, validUpTo)){
            throw new CommonValidationException(apiInContext.getInputRefId(),
                    VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, messages.get(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE), new Throwable());
        }
    }

    public DeviceOverviewInfo prepareOverview(DeviceDetails details, Timestamp fromDate, Timestamp toDate) {
        List<HeartBeatDetails> heartBeatDetailsList = heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(details.getSerialNumber(), fromDate, toDate)
                .orElse(Collections.emptyList());

        HeartBeatDetails latestHeartBeat = heartBeatDetailsList
                .stream()
                .max(Comparator.comparing(HeartBeatDetails::getCreatedTs))
                .orElse(null);

        storeDetailsRepository.findByIdAndIsDeleted(details.getStoreId(), false)
                .ifPresent(storeDetails -> heartBeatInterval = storeDetails.getHeartBeatTimeInterval() != null ? storeDetails.getHeartBeatTimeInterval() : heartBeatInterval);

        if(null == latestHeartBeat) {
            heartBeatDetailsList = heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(details.getSerialNumber()).orElse(Collections.emptyList());
            if(heartBeatDetailsList.isEmpty()) {
                return DeviceOverviewInfo.builder().build();
            } else {
                latestHeartBeat = heartBeatDetailsList.getFirst();
            }
        }
        TerminalOnlineStatus onlineStatus;
        boolean inRange = GTMSCommonUtils.isTimestampWithinRange(latestHeartBeat.getCreatedTs(), heartBeatInterval);

        if (inRange) {
            onlineStatus = TerminalOnlineStatus.ONLINE;
        }
        else {
            onlineStatus = TerminalOnlineStatus.OFFLINE;
        }

        return DeviceOverviewInfo
                .builder()
                .activityGraph(getActivityGraph(heartBeatDetailsList))
                .batteryStatus(latestHeartBeat.getBatteryStatus())
                .currentStorage(latestHeartBeat.getCurrentStorage())
                .totalStorage(latestHeartBeat.getTotalStorage())
                .totalTraffic(getTotalTraffic(heartBeatDetailsList))
                .latitude(latestHeartBeat.getLatitude())
                .longitude(latestHeartBeat.getLongitude())
                .serialNumber(latestHeartBeat.getSerialNumber())
                .trafficGraph(getTrafficGraph(heartBeatDetailsList))
                .swipeGraph(getSwipeCardGraph(heartBeatDetailsList))
                .tapGraph(getTapCardGraph(heartBeatDetailsList))
                .insertGraph(getInsertCardGraph(heartBeatDetailsList))
                .signalGraph(getSignalGraph(heartBeatDetailsList))
                .terminalCreationTime(details.getCreatedTs())
                .lastBootTime(latestHeartBeat.getCreatedTs())
                .simCardSerialNumber(latestHeartBeat.getSimCardSerialNumber())
                .phoneNumber(latestHeartBeat.getPhoneNumber())
                .networkOperator(latestHeartBeat.getSimCardNetworkOperator())
                .apn(latestHeartBeat.getApn())
                .imei(latestHeartBeat.getImei())
                .ipConfig(latestHeartBeat.getIpAddress())
                .batteryRedAlert(latestHeartBeat.getBatteryStatus() < 10)
                .batteryYellowAlert((latestHeartBeat.getBatteryStatus() > 10 && latestHeartBeat.getBatteryStatus() < 30))
                .batteryHealth(latestHeartBeat.getBatteryHealth())
                .batteryCycle(latestHeartBeat.getBatteryCycle())
                .screenDim(latestHeartBeat.getScreenDim())
                .cpuUsage(latestHeartBeat.getCpuUsage())
                .ramUsage(latestHeartBeat.getRamUsage())
                .batteryUsage(latestHeartBeat.getBatteryUsage())
                .model(latestHeartBeat.getModel())
                .screenResolution(latestHeartBeat.getScreenResolution())
                .appFailureInfo(latestHeartBeat.getAppFailureInfo())
                .appVersion(latestHeartBeat.getAppVersion())
                .appName(latestHeartBeat.getAppName())
                .appReleaseInfo(latestHeartBeat.getAppReleaseInfo())
                .installedAppsList(latestHeartBeat.getInstalledAppsList())
                .onlineStatus(onlineStatus)
                .build();
    }

    private Double getTotalTraffic(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.averagingDouble( lhb -> lhb.getNetworkTraffic() != null ? lhb.getNetworkTraffic() : 0));
    }

    public Map<String, Double> getSignalGraph(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.groupingBy(
                        hb -> convertTimestampToString(hb.getCreatedTs()),
                        Collectors.averagingDouble(lhb -> lhb.getSignalsStrength() != null ? lhb.getSignalsStrength() : 0)
                ));
    }

    private Map<String, Long> getInsertCardGraph(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.groupingBy(
                        hb -> convertTimestampToString(hb.getCreatedTs()),
                        Collectors.summingLong(lhb -> lhb.getInsertCount() != null ? lhb.getInsertCount() : 0)
                ));
    }

    private Map<String, Long> getTapCardGraph(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.groupingBy(
                        hb -> convertTimestampToString(hb.getCreatedTs()),
                        Collectors.summingLong(lhb -> lhb.getTapCount() != null ? lhb.getTapCount() : 0)
                ));
    }

    private Map<String, Long> getSwipeCardGraph(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.groupingBy(
                        hb -> convertTimestampToString(hb.getCreatedTs()),
                        Collectors.summingLong(lhb -> lhb.getSwipeCount() != null ? lhb.getSwipeCount() : 0)
                ));
    }

    public Map<String, Double> getTrafficGraph(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.groupingBy(
                        hb -> convertTimestampToString(hb.getCreatedTs()),
                        Collectors.averagingDouble(lhb -> lhb.getNetworkTraffic() != null ? lhb.getNetworkTraffic() : 0)
                ));
    }


    public Map<String, Long> getActivityGraph(List<HeartBeatDetails> heartBeatDetailsList) {
        return heartBeatDetailsList
                .stream()
                .collect(Collectors.groupingBy(
                        hb -> convertTimestampToString(hb.getCreatedTs()),
                        Collectors.collectingAndThen(Collectors.counting(), count -> count * 5)
                ));
    }

    public ReportResponse getDeviceOverviewBySerialNumber(GetDeviceOverviewBySerialNumberRequest request) {
        evaluate(request.getApiInContext());
        ReportInfo reportInfo = request.getReportInfo();
        validateDates(reportInfo,request.getApiInContext());
        Timestamp fromDate = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidFrom());
        Timestamp toDate = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidUpTo());

        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(reportInfo.getSerialNumber(), false);
        if(null == deviceDetails)
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        DeviceOverviewInfo deviceOverviewInfo = prepareOverview(deviceDetails, fromDate, toDate);

        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();

        return getReportResponse(request.getApiInContext(),
                StringUtils.isNotBlank(request.getReportInfo().getSortBy()) ? sortedBy(deviceOverviewInfo, reportRequest) : deviceOverviewInfo,
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    @SuppressWarnings("unchecked")
    public DeviceOverviewInfo sortedBy(DeviceOverviewInfo deviceOverviewInfo, ReportRequest reportRequest){

        deviceOverviewInfo.setSignalGraph((Map<String, Double>) sortBy(deviceOverviewInfo.getSignalGraph(), reportRequest, REPORT_AVERAGE));
        deviceOverviewInfo.setTrafficGraph((Map<String, Double>) sortBy(deviceOverviewInfo.getTrafficGraph(), reportRequest, REPORT_AVERAGE));
        deviceOverviewInfo.setActivityGraph((Map<String, Long>) sortBy(deviceOverviewInfo.getActivityGraph(), reportRequest, REPORT_SUM));
        deviceOverviewInfo.setSwipeGraph((Map<String, Long>) sortBy(deviceOverviewInfo.getSwipeGraph(), reportRequest, REPORT_SUM));
        deviceOverviewInfo.setTapGraph((Map<String, Long>) sortBy(deviceOverviewInfo.getTapGraph(), reportRequest, REPORT_SUM));
        deviceOverviewInfo.setInsertGraph((Map<String, Long>) sortBy(deviceOverviewInfo.getInsertGraph(), reportRequest, REPORT_SUM));

        return deviceOverviewInfo;
    }

    public ReportResponse getSignalStrengthGraph(GetSignalStrengthGraphRequest request) {
        evaluate(request.getApiInContext());
        validateDates(request.getReportInfo(),request.getApiInContext());
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT)) {
            DeviceDetails deviceDetails = deviceDetailsRepository
                    .findBySerialNumberAndIsDeleted(request.getReportInfo().getSerialNumber(), false);
            if (deviceDetails == null)
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
            checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        }

        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();
        reportRequest.setApiInContext(request.getApiInContext());
        Map<String, Double> signalGraph = getSignalGraph(getInBetweenDatesHeartBeatDetailsBySerialNumber(reportRequest));

        return getReportResponse(request.getApiInContext(),
                StringUtils.isNotBlank(request.getReportInfo().getSortBy()) ? sortBy(signalGraph, reportRequest, REPORT_AVERAGE) : signalGraph,
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public Object sortBy(Object graph, ReportRequest reportRequest, String valueType) {

        LocalDate today = LocalDate.now();

        LocalDate start;
        LocalDate end;
        List<Period> periods = new ArrayList<>();

        switch (reportRequest.getReportInfo().getSortBy()) {

            case LAST_DAY:

                end = today;
                start = end.minusDays(1);
                periods.add(new Period(start, start, end));
                break;

            case LAST_WEEK:

                end = today;
                start = end.minusDays(6);
                processLastWeek(start, end, periods);
                break;

            case LAST_MONTH :

                end = today;
                start = end.minusDays(28);
                processLastMonth(start, end, periods);
                break;

            case LAST_YEAR :

                end = today;
                start = end.minusDays(361);
                processLastYear(start, end, periods);
                break;

            default:
                return graph;
        }

        if(valueType.equals(REPORT_AVERAGE)){
            return new TreeMap<>(periods
                    .stream()
                    .collect(Collectors.toMap(
                                    p -> String.valueOf(p.getExactDate()),
                                    p -> new TreeMap<>((Map<String, Double>) graph).entrySet().stream()
                                            .filter(time -> !LocalDate.parse(time.getKey()).isBefore(p.getStart()) && !LocalDate.parse(time.getKey()).isAfter(p.getEnd()))
                                            .mapToDouble(Map.Entry::getValue)
                                            .average()
                                            .orElse(0.0)
                            )
                    )
            );
        }
        else {
            return new TreeMap<>(periods
                    .stream()
                    .collect(Collectors.toMap(
                                    p -> String.valueOf(p.getExactDate()),
                                    p -> new TreeMap<>((Map<String, Long>) graph).entrySet().stream()
                                            .filter(time -> !LocalDate.parse(time.getKey()).isBefore(p.getStart()) && !LocalDate.parse(time.getKey()).isAfter(p.getEnd()))
                                            .mapToLong(Map.Entry::getValue)
                                            .sum()
                            )
                    )
            );
        }

    }

    private void processLastWeek(LocalDate start, LocalDate end, List<Period> periods) {
        LocalDate temp = start;
        for (int day = 1; day <= 7; day++) {
            LocalDate dayStart = temp;
            LocalDate dayEnd = temp.plusDays(1).isAfter(end) ? end : temp.plusDays(1);
            periods.add(new Period(dayStart, dayStart, dayEnd));
            temp = dayEnd;
        }
    }

    private void processLastMonth(LocalDate start, LocalDate end, List<Period> periods) {
        LocalDate temp = start;
        for (int week = 1; week <= 4; week++) {
            LocalDate weekStart = temp;
            LocalDate weekEnd = temp.plusDays(7).isAfter(end) ? end : temp.plusDays(7);
            periods.add(new Period(weekStart, weekStart, weekEnd));
            temp = weekEnd;
        }
    }

    private void processLastYear(LocalDate start, LocalDate end, List<Period> periods) {
        LocalDate temp = start;
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = temp;
            LocalDate monthEnd = temp.plusDays(30).isAfter(end) ? end : temp.plusDays(30);
            periods.add(new Period(monthStart, monthStart, monthEnd));
            temp = monthEnd;
        }
    }


    public List<HeartBeatDetails> getInBetweenDatesHeartBeatDetailsBySerialNumber(ReportRequest request) {
        ReportInfo reportInfo = request.getReportInfo();
        Timestamp fromDate = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidFrom());
        Timestamp toDate = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidUpTo());
        String serialNumber = reportInfo.getSerialNumber();

        return heartBeatDetailsRepository.findInBetweenHeartBeatRecordsBySerialNumber(serialNumber, fromDate, toDate)
                .orElse(Collections.emptyList());
    }

    public ReportResponse getNetworkTrafficGraph(GetNetworkTraficGraphRequest request) {
        evaluate(request.getApiInContext());
        validateDates(request.getReportInfo(),request.getApiInContext());
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT)) {
            DeviceDetails deviceDetails = deviceDetailsRepository
                    .findBySerialNumberAndIsDeleted(request.getReportInfo().getSerialNumber(), false);
            if (deviceDetails == null)
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
            checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        }
        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();
        Map<String, Double> trafficGraph = getTrafficGraph(getInBetweenDatesHeartBeatDetailsBySerialNumber(reportRequest));
        return getReportResponse(request.getApiInContext(),
                StringUtils.isNotBlank(request.getReportInfo().getSortBy()) ? sortBy(trafficGraph, reportRequest, REPORT_AVERAGE) : trafficGraph,
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ReportResponse getActivityGraph(GetActivityGraphRequest request) {
        evaluate(request.getApiInContext());
        validateDates(request.getReportInfo(),request.getApiInContext());
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT)) {
            DeviceDetails deviceDetails = deviceDetailsRepository
                    .findBySerialNumberAndIsDeleted(request.getReportInfo().getSerialNumber(), false);
            if (deviceDetails == null)
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
            checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        }
        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();
        Map<String, Long> activityGraph = getActivityGraph(getInBetweenDatesHeartBeatDetailsBySerialNumber(reportRequest));
        return getReportResponse(request.getApiInContext(),
                StringUtils.isNotBlank(request.getReportInfo().getSortBy()) ? sortBy(activityGraph, reportRequest, REPORT_SUM) : activityGraph,
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }


    @Override
    public void evaluate(ReportRequest reportRequest) throws CommonValidationException {
        // Intentionally left blank
    }

    public ReportResponse getDeviceParametersReport(GetDeviceParameterReportRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();

        List<DeviceDetails> activeDevicesList = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .map(details -> {
                    merchantDetailsRepository.findByIdAndIsDeleted(details.getMerchantId(), false)
                            .ifPresent(merchantDetails -> details.setMerchantName(merchantDetails.getName()));

                    storeDetailsRepository.findByIdAndIsDeleted(details.getStoreId(), false)
                            .ifPresent(storeDetails -> details.setStoreName(storeDetails.getName()));

                    modelDetailsRepository.findByIdAndIsDeleted(details.getModelId(), false)
                            .ifPresent(modelDetails -> details.setModelName(modelDetails.getName()));

                    return details;
                })
                .toList();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<DeviceDetails> pagedDevices = PaginationUtil.paginateList(activeDevicesList, pageable);

        List<ScheduleParameterReport> scheduleParameterReports = pagedDevices.getContent()
                .stream()
                .map(this::prepareScheduleParametersReport)
                .toList();

        PageDetails pageDetails = PageDetails.fromPage(pagedDevices);
        return getReportResponse(request.getApiInContext(), scheduleParameterReports, messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleParameterReport prepareScheduleParametersReport(DeviceDetails details) {
        ScheduledParameterDetails scheduledParameterDetails = scheduledParameterDetailsRepository
                .findBySerialNumberAndIsDeleted(details.getSerialNumber(), false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(params -> !params.getIsDeleted())
                .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                .toList()
                .reversed()
                .stream()
                .findFirst()
                .orElse(null);

        if(null == scheduledParameterDetails) {
            return ScheduleParameterReport
                    .builder()
                    .serialNumber(details.getSerialNumber())
                    .deviceId(details.getId())
                    .merchantName(details.getMerchantName())
                    .modelName(details.getModelName())
                    .storeName(details.getStoreName())
                    .errorMessage("Parameters are not scheduled.")
                    .build();
        }
        return ScheduleParameterReport
                    .builder()
                    .serialNumber(scheduledParameterDetails.getSerialNumber())
                    .deviceId(details.getId())
                    .merchantName(details.getMerchantName())
                    .modelName(details.getModelName())
                    .storeName(details.getStoreName())
                    .jobStatus(scheduledParameterDetails.getStatus())
                    .validFrom(scheduledParameterDetails.getValidFrom())
                    .validUpTo(scheduledParameterDetails.getValidUpTo())
                    .build();
    }

    public ReportResponse getScheduleParametersReportBySerialNumber(GetReportBySerialNumberRequest request) {
        evaluate(request.getApiInContext());
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false);
        if(null == deviceDetails)
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        if (deviceDetails.getStatus().equals(StatusType.BLOCK)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DEVICE_BLOCKED, messages.get(DEVICE_BLOCKED), new Throwable());
        }
        List<ScheduledParameterDetails> scheduledParameterDetailsList = scheduledParameterDetailsRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(params -> !params.getIsDeleted())
                .sorted(Comparator.comparing(ScheduledParameterDetails::getUpdatedTs))
                .toList()
                .reversed();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduledParameterDetails> pagedParams = PaginationUtil.paginateList(scheduledParameterDetailsList, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedParams);

        return getReportResponse(request.getApiInContext(), pagedParams.getContent(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ReportResponse getSwapReport(GetSwapReportRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();

        List<DeviceSwipeReportInfo> swipeReportInfos = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .map(this::prepareSwapReport)
                .flatMap(List::stream)
                .filter(deviceSwipeReportInfo -> !deviceSwipeReportInfo.hasAllNullFields())
                .toList();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<DeviceSwipeReportInfo> pagedSwaps = PaginationUtil.paginateList(swipeReportInfos, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedSwaps);

        return getReportResponse(request.getApiInContext(), pagedSwaps.getContent(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public List<DeviceSwipeReportInfo> prepareSwapReport(DeviceDetails details) {

        List<AuditDetails> swapAuditDetailsList = auditDetailsRepository
                .findByAuditGivenIdAndEventSubType(details.getId(), EventSubType.SWAP)
                .orElse(Collections.emptyList());

        return swapAuditDetailsList
                .stream()
                .map(auditDetails -> {
                    DeviceSwipeReportInfo swipeReportInfo = DeviceSwipeReportInfo.builder().build();
                    Set<KeyBeforeAfter> changed = auditDetails.getChangeset().getChanged();
                    changed.forEach(changedValue -> {
                        if (changedValue.getKey().equalsIgnoreCase("serialNumber")) {
                            swipeReportInfo.setCurrentDeviceSerialNumber(changedValue.getAfter());
                            swipeReportInfo.setSwappedOutDeviceSerialNumber(changedValue.getBefore());
                        } else if (changedValue.getKey().equalsIgnoreCase("updatedTs")) {
                            swipeReportInfo.setSwappedOn(changedValue.getAfter());
                        } else if (changedValue.getKey().equalsIgnoreCase("terminalId")) {
                            swipeReportInfo.setCurrentDeviceTerminalId(changedValue.getAfter());
                            swipeReportInfo.setSwappedOutDeviceTerminalId(changedValue.getBefore());
                        }
                        swipeReportInfo.setDeviceId(auditDetails.getAuditGivenId());
                    });
                    return swipeReportInfo;
                })
                .toList()
                .reversed();
    }

    public ReportResponse getAllModelsAssociatedToDeviceCountAndNames(GetAllModelsAssociatedToDeviceCountAndNameRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();
        if(allDevices.isEmpty())
            allDevices = Collections.emptyList();

        List<CommonOverview> modelsCountAndNames = allDevices
                .stream()
                .filter(details -> !details.getIsDeleted())
                .collect(Collectors.groupingBy(DeviceDetails::getModelName, Collectors.counting()))
                .entrySet()
                .stream()
                .map(entry -> new CommonOverview(entry.getKey(), entry.getValue()))
                .toList();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<CommonOverview> pagedModels = PaginationUtil.paginateList(modelsCountAndNames, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedModels);

        return getReportResponse(request.getApiInContext(), pagedModels.getContent(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ReportResponse getNewlyActivatedDeviceReport(GetNewlyActivatedDeviceReportRequest request) {
        evaluate(request.getApiInContext());
        ReportInfo reportInfo = request.getReportInfo();
        validateDates(reportInfo,request.getApiInContext());
        Timestamp from = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidFrom());
        Timestamp to = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidUpTo());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        Map<String, Long> newlyActivatedDevices = deviceDetailsRepository
                .getNewlyActivatedDevices(from, to)
                .orElse(Collections.emptyList())
                .stream()
                .filter(details -> fetchedMerchantDetails == null || details.getMerchantId().equals(fetchedMerchantDetails.getId()))
                .filter(details -> !details.getIsDeleted() && details.getStatus().equals(StatusType.ACTIVE))
                .collect(Collectors.groupingBy(details -> convertTimestampToString(details.getCreatedTs()), Collectors.counting()));

        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();

        return getReportResponse(request.getApiInContext(),
                StringUtils.isNotBlank(request.getReportInfo().getSortBy()) ? sortBy(newlyActivatedDevices, reportRequest, REPORT_SUM) : newlyActivatedDevices,
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ReportResponse getDeviceOnlineReport(GetDeviceOnlineReportRequest request) {
        evaluate(request.getApiInContext());
        ReportInfo reportInfo = request.getReportInfo();
        validateDates(reportInfo,request.getApiInContext());
        Timestamp from = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidFrom());
        Timestamp to = GTMSCommonUtils.convertStringToTimestamp(reportInfo.getValidUpTo());

        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT)) {
            DeviceDetails deviceDetails = deviceDetailsRepository
                    .findBySerialNumberAndIsDeleted(request.getReportInfo().getSerialNumber(), false);
            if (deviceDetails == null)
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
            checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        }
        Map<String, Long> deviceOnlineReport = heartBeatDetailsRepository
                .findInBetweenHeartBeatRecords(from, to)
                .orElse(Collections.emptyList())
                .stream()
                .collect(Collectors.groupingBy(heartBeatDetails ->
                                convertTimestampToString(heartBeatDetails.getCreatedTs()),
                        Collectors.mapping(HeartBeatDetails::getSerialNumber, Collectors.toSet())
                ))
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> (long) entry.getValue().size()));

        ReportRequest reportRequest = ReportRequest
                .builder()
                .reportInfo(
                        ReportInfo
                                .builder()
                                .serialNumber(request.getReportInfo().getSerialNumber())
                                .validFrom(request.getReportInfo().getValidFrom())
                                .validUpTo(request.getReportInfo().getValidUpTo())
                                .sortBy(request.getReportInfo().getSortBy())
                                .build()
                )
                .build();

        return getReportResponse(request.getApiInContext(),
                StringUtils.isNotBlank(request.getReportInfo().getSortBy()) ? sortBy(deviceOnlineReport, reportRequest, REPORT_SUM) : deviceOnlineReport,
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ReportResponse getAllDeviceAuditReport(GetDeviceAuditRequest request) {

        evaluate(request.getApiInContext());
        List<AuditDetails> auditDetailsList = auditDetailsRepository.findByEventType(EventType.DEVICE).orElse(Collections.emptyList());

        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> allDevices = fetchedMerchantDetails != null ?
                deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList())
                : deviceDetailsRepository.findAll();
        Set<UUID> deviceIds = allDevices.stream().map(DeviceDetails::getId).collect(Collectors.toSet());

        Map<UUID, List<AuditReportResponse>> allDeviceAuditReport = auditDetailsList
                .stream()
                .filter(auditDetails -> auditDetails.getEventType().equals(EventType.DEVICE))
                .filter(auditDetails -> deviceIds.contains(auditDetails.getAuditGivenId()))
                .collect(Collectors.groupingBy(
                        AuditDetails::getAuditGivenId,
                        LinkedHashMap::new,
                        Collectors.mapping(auditDetails -> new AuditReportResponse(
                                        auditDetails.getAuditMessage(),
                                        convertTimestampToString(auditDetails.getCreatedTs())),
                                Collectors.toUnmodifiableList())

                ));

        List<Map.Entry<UUID, List<AuditReportResponse>>> entries = new ArrayList<>(allDeviceAuditReport.entrySet());
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<Map.Entry<UUID, List<AuditReportResponse>>> pagedEntries = PaginationUtil.paginateList(entries, pageable);

        Map<UUID, List<AuditReportResponse>> pagedAuditReport = pagedEntries.getContent()
                .stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (v1, v2) -> v1,
                        LinkedHashMap::new
                ));

        PageDetails pageDetails = PageDetails.fromPage(pagedEntries);
        return getReportResponse(request.getApiInContext(), pagedAuditReport, messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ReportResponse getDeviceAssociateAuditReport(GetDeviceAssociatedAuditReportRequest request) {

        evaluate(request.getApiInContext());
        UUID deviceId = request.getGtmsCommonRequest().getId();
        DeviceDetails deviceDetails = deviceDetailsRepository.findByIdAndIsDeleted(deviceId, false)
                .orElseThrow(
                        () -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable())
                );
        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        List<AuditReportResponse> deviceAuditReport = auditDetailsRepository.findByAuditGivenId(deviceDetails.getId())
                .orElse(Collections.emptyList())
                .stream()
                .filter(auditDetails -> auditDetails.getEventType().name().equalsIgnoreCase(EventType.DEVICE.name()))
                .map(auditDetails -> new AuditReportResponse( auditDetails.getAuditMessage(), convertTimestampToString(auditDetails.getCreatedTs())))
                .toList();

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<AuditReportResponse> pagedAudit = PaginationUtil.paginateList(deviceAuditReport, pageable);
        PageDetails pageDetails = PageDetails.fromPage(pagedAudit);

        return getReportResponse(request.getApiInContext(), pagedAudit.getContent(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }
}
