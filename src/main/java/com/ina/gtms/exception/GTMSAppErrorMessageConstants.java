package com.ina.gtms.exception;

public class GTMSAppErrorMessageConstants {

    private GTMSAppErrorMessageConstants() {
    }

    public static final String INTERNAL_SERVER_ERROR = "0500";
    public static final String INVALID_UUID = "gtmsCommonRequest.id must be a valid UUID";
    public static final String INVALID_TIME_FORMAT = "Invalid date,time format, please enter valid date,time format (yyyy-MM-dd-HH-mm)";
    public static final String INVALID_REQUEST = "Invalid request. Please try with valid request";
    public static final String IUS_MERCHANT_DUPLICATE_NAME = "Merchant already exists with given name";
    public static final String UNPROCESSABLE_ENTITY = "422";
    public static final String DUPLICATE_DEVICE = "TMS-5012";
    public static final String INVALID_DEVICE = "TMS-5013";
    public static final String DEVICE_BLOCKED = "TMS-5062";
    public static final String MERCHANT_INACTIVE = "TMS-5063";
    public static final String DUPLICATE_MODEL = "TMS-5015";
    public static final String INVALID_MODEL_ID = "TMS-5016";
    public static final String DUPLICATE_MODEL_NAME = "TMS-5017";
    public static final String DUPLICATE_ACQUIRER_NAME = "TMS-7004";
    public static final String DUPLICATE_ACQUIRER_ID = "TMS-7005";
    public static final String DUPLICATE_ACQUIRER_NAME_OR_GIVEN_ID = "TMS-7006";
    public static final String INVALID_ACQUIRER_ID = "TMS-7007";
    public static final String DUPLICATE_STORE_NAME = "TMS-7008";
    public static final String INVALID_MERCHANT_ID = "TMS-7009";
    public static final String INVALID_STORE_ID = "TMS-7010";
    public static final String DUPLICATE_MERCHANT_NAME = "TMS-7050";
    public static final String DUPLICATE_MERCHANT_GIVEN_ID = "TMS-7051";
    public static final String INVALID_SCHEDULE_PARAMETER_ID = "TMS-7012";
    public static final String DUPLICATE_SCHEDULE_PARAMETER_INFO = "TMS-7013";
    public static final String MERCHANT_DEVICE_CAN_NOT_DELETED = "TMS-7015";
    public static final String MODEL_CAN_NOT_DELETED = "TMS-7016";
    public static final String INVALID_VALID_FROM_DATE = "TMS-7019";
    public static final String TMS_DUPLICATE_PARAMETER_INFO = "TMS-7020";
    public static final String INVALID_PARAMETER_ID = "TMS-7021";
    public static final String MERCHANT_ACQUIRER_CAN_NOT_DELETED = "TMS-7022";
    public static final String MERCHANT_STORE_CAN_NOT_DELETED = "TMS-7023";
    public static final String STORE_DEVICE_CAN_NOT_DELETED = "TMS-7024";
    public static final String INVALID_VALID_UP_TO_DATE = "TMS-7025";
    public static final String INA_TXN_SERVICE_IS_NOT_REACHABLE = "TMS-7026";
    public static final String INVALID_SCHEDULE_SERIAL_NUMBER = "TMS-7027";
    public static final String VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE = "TMS-7028";
    public static final String INA_TXN_TOO_LONG_SERIAL_NUMBER = "TMS-7029";
    public static final String INA_TXN_TOO_LONG_TERMINAL_ID = "TMS-7030";
    public static final String INA_TXN_INVALID_VALID_ACQUIRER_ID = "TMS-7031";
    public static final String NO_CHANGE_IN_PARAMETER_INFO = "TMS-7032";
    public static final String NO_DEVICES_ARE_ASSOCIATED_WITH_GIVEN_STORE_ID = "TMS-7033";
    public static final String INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES = "TMS-7034";
    public static final String MERCHANT_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND = "TMS-7035";
    public static final String STORE_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND = "TMS-7036";
    public static final String DEVICE_ASSOCIATED_SCHEDULE_PARAMETER_ARE_FOUND_NOT_UPDATE = "TMS-7037";
    public static final String DEVICE_ASSOCIATED_SCHEDULE_PARAMETER_ARE_FOUND_NOT_DELETE = "TMS-7038";
    public static final String INVALID_TERMINAL_ID = "TMS-7039";
    public static final String CONFIG_FILES_ALREADY_EXISTS = "TMS-7040";
    public static final String INVALID_CONFIG_ID = "TMS-7041";
    public static final String NO_CHANGE_IN_CONFIG_INFO = "TMS-7042";
    public static final String MERCHANT_ASSOCIATED_CONFIG_FILES_NOT_FOUND = "TMS-7043";
    public static final String SCHEDULE_CONFIG_FILES_ALREADY_EXISTS = "TMS-7044";
    public static final String INVALID_SCHEDULE_CONFIG_FILES_ID = "TMS-7045";
    public static final String STORE_ASSOCIATED_SCHEDULE_CONFIG_FILES_NOT_FOUND = "TMS-7046";
    public static final String NO_CHANGE_IN_SCHEDULE_CONFIG_INFO = "TMS-7048";
    public static final String ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND = "TMS-7049";
    public static final String MERCHANT_ASSOCIATED_MODELS_NOT_FOUND = "TMS-7052";
    public static final String STORE_ASSOCIATED_MODELS_NOT_FOUND = "TMS-7053";
    public static final String MERCHANT_ASSOCIATED_STORES_NOT_FOUND = "TMS-7054";
    public static final String MERCHANT_ASSOCIATED_DEVICES_NOT_FOUND = "TMS-7055";
    public static final String MERCHANT_ASSOCIATED_PARAMETERS_NOT_FOUND = "TMS-7056";
    public static final String DEVICE_ASSOCIATED_SCHEDULE_CONFIG_FILES_ARE_FOUND_NOT_UPDATE = "TMS-7057";
    public static final String DEVICE_ASSOCIATED_SCHEDULE_CONFIG_FILES_ARE_FOUND_NOT_DELETE = "TMS-7058";
    public static final String INVALID_SERIAL_NUMBER = "TMS-7059";
    public static final String INVALID_MERCHANT_NAME = "TMS-7060";
    public static final String INVALID_MODEL_NAME = "TMS-7061";
    public static final String INVALID_STORE_NAME = "TMS-7062";
    public static final String STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT = "TMS-7063";
    public static final String SERIAL_NUMBER_NOT_MATCH = "TMS-7064";
    public static final String TERMINAL_ID_NOT_MATCH = "TMS-7065";
    public static final String PP_NAME_NOT_MATCH = "TMS-7066";
    public static final String PP_ID_NOT_MATCH = "TMS-7067";
    public static final String NO_CHANGE_IN_SERIAL_NUMBER_OR_TERMINAL_ID = "TMS-7068";
    public static final String SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME = "TMS-7069";
    public static final String ACQUIRER_CANNOT_BE_DELETED = "TMS-7070";
    public static final String CONFIG_FILES_CANNOT_BE_DELETED = "TMS-7071";
    public static final String PARAMETERS_CANNOT_BE_DELETED = "TMS-7072";
    public static final String REPORT_INVALID_SORT_BY_VALUE = "TMS-7073";
    public static final String MID_NOT_MATCH = "TMS-7074";
    public static final String POS_LOGS_NOT_FOUND = "TMS-7075";
    public static final String DEVICE_ASSOCIATED_ALL_TYPE_OF_SCHEDULE_FILES_ARE_FOUND_NOT_UPDATE = "TMS-7076";
    public static final String DEVICE_ASSOCIATED_ALL_TYPE_OF_SCHEDULE_FILES_ARE_FOUND = "TMS-7077";
    public static final String PACKAGE_FILES_ALREADY_EXISTS = "TMS-7078";
    public static final String INVALID_PACKAGE_ID = "TMS-7079";
    public static final String ACTIVE_STATUS_PACKAGE_FILES_CANNOT_BE_MODIFIED = "TMS-7080";
    public static final String MERCHANT_ASSOCIATED_PACKAGE_FILES_NOT_FOUND = "TMS-7081";
    public static final String PACKAGE_FILES_CANNOT_BE_DELETED = "TMS-7082";
    public static final String SCHEDULE_PACKAGE_FILES_ALREADY_EXISTS = "TMS-7083";
    public static final String INVALID_SCHEDULE_PACKAGE_FILES_ID = "TMS-7084";
    public static final String STORE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_FOUND = "TMS-7085";
    public static final String NO_CHANGE_IN_LIST_OF_FILES = "TMS-7086";
    public static final String ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND = "TMS-7087";
    public static final String MERCHANT_IS_INACTIVE = "TMS-7088";
    public static final String DEVICE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_ARE_FOUND_NOT_UPDATE = "TMS-7089";
    public static final String DEVICE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_ALLOWED = "TMS-7090";
    public static final String MERCHANT_ASSOCIATED_PACKAGE_FILES_AND_FILE_TYPE_NOT_FOUND = "TMS-7091";

    public static final String MERCHANT_NOT_ELIGIBLE_FOR_ACQUIRER = "TMS-7092";
    public static final String MERCHANT_NOT_ELIGIBLE_FOR_MODEL = "TMS-7093";

    public static final String INVALID_MERCHANT_TOKEN = "TMS-8001";
    public static final String WRONG_UUID = "TMS-8002";
    public static final String ACCESS_DENIED = "TMS-8003";

    public static final String FILE_CONTENT_TYPE_NOT_ALLOWED = "TMS-9001";
    public static final String WEB_LOGO_SHOULD_NOT_EMPTY = "TMS-9002";
    public static final String WEB_LOGO_TYPE_NOT_ALLOWED = "TMS-9003";
    public static final String WEB_LOGO_DETAILS_NOT_FOUND = "TMS-9004";
    public static final String FILES_UPLOAD_DTO_LIST_NOT_VALID = "TMS-9005";


    public static final String INA_KEY_AUTH_SERVICE_IS_NOT_REACHABLE = "TMS-9006";

    public static final String DUPLICATE_SCHEDULE_RKI_INFO = "TMS-9007";
    public static final String INVALID_SCHEDULE_RKI_ID = "TMS-9008";
    public static final String STORE_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND = "TMS-9009";
    public static final String MERCHANT_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND = "TMS-9010";
    public static final String ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND = "TMS-9011";
    public static final String NO_CHANGE_IN_SCHEDULE_RKI = "TMS-9012";

    public static final String MAX_DEVICE_COUNT_LIMIT_REACHED = "TMS-9013";
    public static final String MAX_RKI_COUNT_LIMIT_REACHED = "TMS-9014";


    public static final String INVALID_MAX_DEVICE_COUNT_REQUEST_ID = "TMS-9051";

    public static final String REQUESTED_COUNT_NOT_PERMITTED_MERCHANT="TMS-9052";

    public static final String REQUESTED_DECREASE_NOT_ALLOWED = "TMS-9053";
    public static final String REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT = "TMS-9054";
    public static final String DEVICE_PENDING_REQUEST_ALREADY_EXISTS = "TMS-9055";
    public static final String RKI_PENDING_REQUEST_ALREADY_EXISTS = "TMS-9067";
    public static final String MERCHANT_HAS_PENDING_REQUEST = "TMS-9056";
    public static final String STORE_HAS_PENDING_REQUEST = "TMS-9057";
    public static final String RKI_REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT = "TMS-9058";
    public static final String INVALID_MAX_RKI_COUNT_REQUEST_ID = "TMS-9059";
    public static final String MERCHANT_HAS_RKI_PENDING_REQUEST = "TMS-9060";

    public static final String DUPLICATE_SCHEDULE_DEVICE_ACTIONS_INFO = "TMS-9061";
    public static final String INVALID_SCHEDULE_DEVICE_ACTIONS_ID = "TMS-9062";
    public static final String STORE_ASSOCIATED_SCHEDULE_DEVICE_ACTIONS_NOT_FOUND = "TMS-9063";
    public static final String ACTIVE_STATUS_SCHEDULE_DEVICE_ACTIONS_ARE_NOT_FOUND = "TMS-9065";
    public static final String NO_CHANGE_IN_SCHEDULE_DEVICE_ACTIONS = "TMS-9066";

}
