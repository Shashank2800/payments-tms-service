package com.ina.gtms.constants;

public class ApiConstants {
    private ApiConstants(){
    }

    public static final String API_ROOT = "api/ina";
    public static final String API_V1_ROOT = "api/v1/ina";
    public static final String API_ROOT_TMS = API_ROOT+"/tms";
    public static  final String API_ROOT_TMS_DEVICE =API_ROOT_TMS+"/device";
    public static final String API_ROOT_TMS_MODEL =API_ROOT_TMS+"/model";
    public static final String API_ROOT_TMS_FOLDER =API_ROOT_TMS+"/folder";
    public static final String API_ROOT_TMS_PACKAGE =API_ROOT_TMS+"/package/";
    public static final String API_ROOT_TMS_SCHEDULE =API_ROOT_TMS+"/schedule";
    public static final String API_ROOT_TMS_PARAMETER =API_ROOT_TMS+"/parameter";
    public static final String API_ROOT_TMS_HEART_BEAT =API_ROOT_TMS+"/heartbeat";
    public static final String API_ROOT_TMS_REPORTS =API_ROOT_TMS+"/reports";
    public static final String API_ROOT_TMS_PARAMETER_BATCH =API_ROOT_TMS+"/parameter/batch";
    public static final String PARAMETERS_BATCH_IMPORT_CREATE = "/import/create";
    public static final String PARAMETERS_BATCH_CREATE = "/create";
    public static final String PARAMETERS_BATCH_UPDATE = "/update";
    public static final String PARAMETERS_BATCH_LIST ="/getList" ;
    public static final String API_ROOT_TMS_DEPLOYMENT = API_ROOT_TMS+"/deployment" ;
    public static final String API_ROOT_TMS_BULK_JOB =API_ROOT_TMS+"/bulkJob";

    public static final String API_ROOT_TMS_DEPLOYMENT_TEST = API_ROOT_TMS+"/test"+"/deployment" ;
    public static final String ALL_EVENT_REPORT="search";
    public static final String DEVICE_COUNT_REPORT ="deviceCount";
    public static final String APK_PACKAGE_COUNT_REPORT ="apkPackage";
    public static final String MODEL_COUNT_REPORT ="modelsReport";

    public static final String TMS_USER = "TMS_USER";
    public static final String MERCHANT = "MERCHANT";
    public static final String AUTHORIZATION = "Authorization";

    public static final String EACH_MODEL_COUNT_REPORT ="eachModelCountReport";

    public static final String BATCH_TERMINAL_LINK="batchTerminalLink";
    public  static  final String API_ROOT_MERCHANT=API_ROOT_TMS+"/merchant";

    public static final String APP_CODE = "app_code";
    public static final String MSP_APP_CODE = "INA-MSP";

    public static final String SUFFIX = "/";
    public static final String LOGO = "/logo";

    // Merchant API Constants
    public static final String MERCHANT_CREATE = "add";
    public static final String MERCHANT_DELETE = "delete";
    public static final String MERCHANT_UPDATE = "update";
    public static final String MERCHANT_GET = "get";
    public static final String GET_ALL_MERCHANT = "getAll";
    public static final String GET_ALL_MERCHANT_WITH_STORES = "getAllMerchantWithStores";
    public static final String MERCHANTS_BULK_CREATE = "merchantsBulkCreate";
    public static final String MERCHANT_STATUS_UPDATE = "updateStatusActiveOrInActive";
    public static final String API_PUSH_UPDATE_TO_ALL_MERCHANTS = "pushUpdateToAllMerchants";
    public static final String FOR_MERCHANTS = "ForMerchant";

    // Device API Constants
    public static final String DEVICE_CREATE = "add";
    public static final String DEVICE_UPDATE = "update";
    public static final String DEVICE_SWAP = "swap";
    public static final String DEVICE_SELECT = "select";
    public static final String DEVICE_DELETE = "delete";
    public static final String DEVICE_GET_BY_SERIAL_NUMBER = "getDeviceBySNo";
    public static final String REGISTER_DEVICE_FOR_POS = "registerDevice";
    public static final String DEVICE_GET_ALL = "getAll";
    public static final String DEVICES_GET_ALL_BY_MERCHANT_ID = "getAllDevicesByMerchantId";
    public static final String DEVICES_GET_ALL_BY_STORE_ID = "getAllDevicesByStoreId";
    public static final String DEVICE_BULK_CREATE = "devicesBulkCreate";
    public static final String GET_ALL_COUNTS = "getAllCounts";
    public static final String DEVICE_BULK_BLOCK_OR_UNBLOCK = "bulkBlockOrUnBlock";
    public static final String PUSH_FCM_ACCESS_TOKEN = "pushFcmAccessToken";
    public static final String BULK_DELETE = "bulkDelete";

    // Model API Constants
    public static final String MODEL_DELETE = "delete";
    public static final String MODEL_CREATE = "add";
    public static final String MODEL_UPDATE = "update";
    public static final String MODEL_SELECT = "select";
    public static final String MODEL_GET_ALL = "getAll";
    public static final String MODEL_GET_ALL_ASSOCIATED_WITH_MERCHANT = "getAllModelsAssociatedWithMerchant";
    public static final String MODEL_GET_ALL_ASSOCIATED_WITH_STORE = "getAllModelsAssociatedWithStore";
    public static final String MODEL_BULK_CREATE = "modelsBulkCreate";
    public static final String MODEL_BULK_DELETE = "modelsBulkDelete";

    // Package API Constants
    public static final String PACKAGE_CREATE = "add";
    public static final String PACKAGE_DOWNLOAD ="downloadFile";
    public static final String PACKAGE_UPDATE = "update";
    public static final String PACKAGE_DELETE = "delete";
    public static final String PACKAGE_SELECT = "select";
    public static final String GET_ALL_PACKAGES = "getAllPackages";

    // Store API Constants
    public static final String  API_ROOT_TMS_STORE =API_ROOT_TMS+"/store";
    public static final String CREATE_STORE = "add";
    public static final String STORE_SELECT = "select";
    public static final String GET_ALL_STORE = "getAll";
    public static final String STORE_UPDATE = "update";
    public static final String STORE_DELETE = "delete";
    public static final String GET_ALL_MERCHANT_ASSOCIATED_STORES = "getAllMerchantAssociatedStores";

    // Parameter API Constants
    public static final String CREATE_PARAMETER = "add";
    public static final String SELECT_PARAMETER = "select";
    public static final String UPDATE_PARAMETER = "update";
    public static final String DELETE_PARAMETER = "delete";
    public static final String GET_ALL_PARAMETERS = "getAll";
    public static final String GET_MERCHANT_ASSOCIATED_PARAMETERS = "getAllMerchantAssociatedParameters";

    // schedule parameter API constants
    public static final String API_ROOT_GTMS_SCHEDULE_PARAMETER =API_ROOT_TMS+"/scheduleParameter";
    public static final String SCHEDULE_PARAMETER_CREATE = "add";
    public static final String SCHEDULE_PARAMETER_UPDATE = "update";
    public static final String SCHEDULE_PARAMETER_SELECT = "select";
    public static final String SCHEDULE_PARAMETER_DELETE = "delete";
    public static final String GET_ALL_SCHEDULE_PARAMETERS = "getAll";
    public static final String GET_MERCHANT_ASSOCIATED_SCHEDULE_PARAMETER = "getMerchantAssociatedScheduleParameters";
    public static final String GET_STORE_ASSOCIATED_SCHEDULE_PARAMETER = "getStoreAssociatedScheduleParameters";
    public static final String GET_TERMINAL_PARAMETERS = "getTerminalParameters";
    public static final String UPDATE_ACKNOWLEDGEMENT = "updateAcknowledgement";
    public static final String GET_BY_SERIAL_NUMBER = "getBySerialNumber";

    //schedule rki API constants
    public static final String API_ROOT_GTMS_SCHEDULE_RKI =API_ROOT_TMS+"/scheduleRki";
    public static final String SCHEDULE_RKI_CREATE = "add";
    public static final String SCHEDULE_RKI_UPDATE = "update";
    public static final String SCHEDULE_RKI_SELECT = "select";
    public static final String SCHEDULE_RKI_DELETE = "delete";
    public static final String GET_ALL_SCHEDULE_RKI = "getAllScheduleRki";
    public static final String GET_MERCHANT_ASSOCIATED_SCHEDULE_RKI = "getMerchantAssociatedRki";
    public static final String GET_STORE_ASSOCIATED_SCHEDULE_RKI = "getStoreAssociatedRki";
    public static final String GET_MAX_RKI_COUNT_LIMIT = "getMaxRkiCountLimit";
    public static final String UPDATE_SCHEDULE_RKI_ACKNOWLEDGEMENT = "terminalAcknowledgement";
    public static final String GET_ALL_RKI_KEYS_ACTION_STATUS = "getAllRkiKeysActionStatus";


    // Reports API constants
    public static final String DEVICE_CONNECTION_REPORT = "getDeviceConnectionsReport";
    public static final String DEVICE_HEART_BEAT_REPORT = "getDeviceHeartBeatReport";
    public static final String DEVICE_HEART_BEAT_REPORT_BY_SERIAL_NUMBER = "getDeviceHeartBeatReportBySerialNumber";
    public static final String DEVICE_SEARCH_REPORT = "getDeviceSearchReport";
    public static final String DEVICE_OVERVIEW_REPORT = "getDeviceOverview";
    public static final String DEVICE_OVERVIEW_REPORT_BY_SERIAL_NUMBER = "getDeviceOverviewBySerialNumber";
    public static final String DEVICE_PARAMETER_STATUS_REPORT = "getDeviceParameterStatusReport";
    public static final String DEVICE_PARAMETER_STATUS_REPORT_BY_SERIAL_NUMBER = "getDeviceParameterStatusReportBySerialNumber";
    public static final String DEVICE_SWAP_REPORT = "getDeviceSwapReport";
    public static final String MODEL_NAMES_AND_COUNTS_REPORT = "getModelsNameAndCountReport";
    public static final String NEWLY_ACTIVATED_DEVICE_REPORTS = "getNewlyActivatedDevicesReport";
    public static final String DEVICE_ONLINE_REPORT = "getDeviceOnlineReport";
    public static final String DEVICE_SIGNAL_STRENGTH_REPORT = "getSignalStrengthReport";
    public static final String DEVICE_TRAFFIC_GRAPH_REPORT = "getTrafficGraphReport";
    public static final String DEVICE_ACTIVITY_GRAPH_REPORT = "getActivityGraphReport";
    public static final String GET_ALL_DEVICE_AUDIT_REPORT = "getAllDeviceAuditReport";
    public static final String GET_DEVICE_ASSOCIATED_AUDIT_REPORT = "getDeviceAssociateAuditReport";

    // Acquirer API constants
    public static final String API_ROOT_TMS_TXN_ACQUIRER = API_ROOT_TMS+"/acquirerTxn";
    public static final String ACQUIRER_TXN_DELETE = "delete";
    public static final String ACQUIRER_TXN_CREATE = "add";
    public static final String ACQUIRER_TXN_UPDATE = "update";
    public static final String ACQUIRER_TXN_SELECT = "select";
    public static final String ACQUIRER_TXN_GET_ALL = "getAll";
    public static final String GET_DEVICE_ASSOCIATED_ACQUIRERS = "getDeviceAssociatedAcquirers";
    public static final String ACQUIRERS_TXN_BULK_CREATE = "acquirersTxnBulkCreate";

    // HeartBeat API constants
    public static final String HEARTBEAT_CREATE = "add";

    // Health API constants
    public static final String HEALTH_ENDPOINT = "/health";

    // ConfigFiles API constants
    public static final String API_ROOT_TMS_CONFIG_FILES = API_ROOT_TMS+"/configFiles";
    public static final String CONFIG_FILES_CREATE = "add";
    public static final String CONFIG_FILES_GET_BY_ID = "select";
    public static final String CONFIG_FILES_UPDATE = "update";
    public static final String CONFIG_FILES_DELETE = "delete";
    public static final String CONFIG_FILES_GET_ALL = "getAll";
    public static final String CONFIG_FILES_GET_BY_MERCHANT_ID = "getByMerchantId";

    // ScheduleConfigFiles API constants
    public static final String API_ROOT_TMS_SCHEDULE_CONFIG_FILES = API_ROOT_TMS+"/scheduleConfigFiles";
    public static final String SCHEDULE_CONFIG_FILES_CREATE = "add";
    public static final String SCHEDULE_CONFIG_FILES_GET_BY_ID = "select";
    public static final String SCHEDULE_CONFIG_FILES_UPDATE = "update";
    public static final String SCHEDULE_CONFIG_FILES_DELETE = "delete";
    public static final String SCHEDULE_CONFIG_FILES_GET_ALL = "getAll";
    public static final String SCHEDULE_CONFIG_FILES_GET_BY_STORE_ID = "getByStoreId";
    public static final String GET_TERMINAL_CONFIG_FILES = "getForTerminal";
    public static final String UPDATE_CONFIG_FILES_ACKNOWLEDGEMENT = "terminalAcknowledgement";

    // PosLogs API constants
    public static final String API_ROOT_TMS_POS_LOGS = API_ROOT_TMS+"/posLogs";
    public static final String POS_LOGS_CREATE = "add";
    public static final String POS_LOGS_GET_BY_SERIAL_NUMBER = "getBySerialNumber";

    // PackageFiles API constants
    public static final String API_ROOT_TMS_PACKAGE_FILES = API_ROOT_TMS+"/packageFiles";
    public static final String PACKAGE_FILES_CREATE = "add";
    public static final String PACKAGE_FILES_GET_BY_ID = "select";
    public static final String PACKAGE_FILES_UPDATE = "update";
    public static final String PACKAGE_FILES_DELETE = "delete";
    public static final String PACKAGE_FILES_GET_ALL = "getAll";
    public static final String PACKAGE_FILES_GET_BY_MERCHANT_ID = "getByMerchantId";
    public static final String PACKAGE_FILES_INDIVIDUAL_DELETE = "individualDelete";

    // SchedulePackageFiles API constants
    public static final String API_ROOT_TMS_SCHEDULE_PACKAGE_FILES = API_ROOT_TMS+"/schedulePackageFiles";
    public static final String SCHEDULE_PACKAGE_FILES_CREATE = "add";
    public static final String SCHEDULE_PACKAGE_FILES_GET_BY_ID = "select";
    public static final String SCHEDULE_PACKAGE_FILES_UPDATE = "update";
    public static final String SCHEDULE_PACKAGE_FILES_DELETE = "delete";
    public static final String SCHEDULE_PACKAGE_FILES_GET_ALL = "getAll";
    public static final String SCHEDULE_PACKAGE_FILES_GET_BY_STORE_ID = "getByStoreId";
    public static final String GET_TERMINAL_PACKAGE_FILES = "getForTerminal";
    public static final String UPDATE_PACKAGE_FILES_ACKNOWLEDGEMENT = "terminalAcknowledgement";

    //schedule device actions API constants
    public static final String API_ROOT_TMS_SCHEDULE_DEVICE_ACTIONS = API_ROOT_TMS+"/scheduleDeviceActions";
    public static final String SCHEDULE_DEVICE_ACTIONS_CREATE = "add";
    public static final String SCHEDULE_DEVICE_ACTIONS_UPDATE = "update";
    public static final String SCHEDULE_DEVICE_ACTIONS_GET_BY_ID = "select";
    public static final String SCHEDULE_DEVICE_ACTIONS_DELETE = "delete";
    public static final String SCHEDULE_DEVICE_ACTIONS_GET_ALL = "getAllScheduleDeviceActions";
    public static final String SCHEDULE_DEVICE_ACTIONS_GET_BY_STORE_ID = "getStoreAssociatedScheduleDeviceActions";
    public static final String UPDATE_DEVICE_ACTIONS_ACKNOWLEDGEMENT = "terminalAcknowledgement";


    // WebLogoDetails API constants
    public static final String API_ROOT_TMS_WEB_LOGO = API_ROOT_TMS+"/webLogo";
    public static final String WEB_LOGO_ADD = "add";
    public static final String WEB_LOGO_GET = "get";


    //setupDeviceAuth Related Api's
    public static final String API_DEVICE_AUTH = API_V1_ROOT+"/device";
    public static final String SETUP_DEVICE_AUTH = "/setupDeviceAuth";

    //MakerChecker Related Api's
    public static final String API_MAKER_CHECKER = API_ROOT_TMS+"/makerChecker";
    public static final String MERCHANT_DEVICE_COUNT_UPDATE = "maxDeviceCountRequest/create";
    public static final String DELETE_DEVICES_TO_REDUCE_MAX_DEVICE_COUNT = "maxDeviceCountRequest/deleteDevicesToReduceMaxDeviceCount";
    public static final String UPDATE_STORES_TO_REDUCE_MAX_DEVICE_COUNT = "maxDeviceCountRequest/updateStoresToReduceMaxDeviceCount";
    public static final String FETCH_ALL_MAX_DEVICE_COUNT_REQUESTS = "maxDeviceCountRequest/fetchAll";
    public static final String FETCH_ALL_PENDING_MAX_DEVICE_COUNT_REQUESTS = "maxDeviceCountRequest/fetchAllByPendingStatus";
    public static final String APPROVE_OR_REJECT = "maxDeviceCountRequest/approveOrReject";
    public static final String CHECK_WHETHER_DEVICE_REQUEST_EXIST = "maxDeviceCountRequest/checkWhetherDeviceRequestExist";

    public static final String MERCHANT_RKI_COUNT_UPDATE = "maxRkiCountRequest/create";
    public static final String FETCH_ALL_MAX_RKI_COUNT_REQUESTS = "maxRkiCountRequest/fetchAll";
    public static final String FETCH_ALL_PENDING_MAX_RKI_COUNT_REQUESTS = "maxRkiCountRequest/fetchAllByPendingStatus";
    public static final String APPROVE_OR_REJECT_MAX_RKI_COUNT = "maxRkiCountRequest/approveOrReject";

}
