CREATE TABLE IF NOT EXISTS "bonus_hub_demo".acquirer_tnx_details
(
    id uuid NOT NULL,
    address character varying(100) COLLATE pg_catalog."default",
    city character varying(50) COLLATE pg_catalog."default",
    connectivity_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    country character varying(255) COLLATE pg_catalog."default",
    data_enc_required integer NOT NULL,
    entered_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    entered_date timestamp(6) without time zone NOT NULL,
    mac_check_required integer NOT NULL,
    pin_code character varying(255) COLLATE pg_catalog."default",
    pin_trans_required integer NOT NULL,
    pp_base_url character varying(255) COLLATE pg_catalog."default" NOT NULL,
    pp_id integer NOT NULL,
    pp_mw_requester_id character varying(255) COLLATE pg_catalog."default",
    pp_name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    service_auth_enabled boolean NOT NULL,
    service_auth_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    service_data_protocol character varying(255) COLLATE pg_catalog."default" NOT NULL,
    state character varying(255) COLLATE pg_catalog."default",
    status character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default",
    updated_date timestamp(6) without time zone,
    CONSTRAINT acquirer_tnx_details_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".audit_details
(
    id uuid NOT NULL,
    audit_given_id uuid NOT NULL,
    audit_message character varying(255) COLLATE pg_catalog."default" NOT NULL,
    changeset jsonb NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    event_sub_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    event_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    CONSTRAINT audit_details_pkey PRIMARY KEY (id),
    CONSTRAINT audit_details_event_sub_type_check CHECK (event_sub_type::text = ANY (ARRAY['CREATE'::character varying, 'UPDATE'::character varying, 'DELETE'::character varying, 'SEARCH'::character varying, 'ACTIVATE'::character varying, 'DEACTIVATE'::character varying, 'VERIFY_EMAIL'::character varying, 'CRD_RESET'::character varying, 'RESEND_VERIFY_LINK'::character varying, 'FORGOT_CRED'::character varying, 'RESET_CRED'::character varying, 'USER_ID_VALIDATE'::character varying, 'USER_CRD_VALIDATE'::character varying, 'GENERATE_TOKEN'::character varying, 'VERIFY_PHONE'::character varying, 'VERIFY_OTP'::character varying, 'SWAP'::character varying, 'DEPLOYMENT_DOWNLOAD'::character varying, 'BLOCK'::character varying, 'UNBLOCK'::character varying]::text[])),
    CONSTRAINT audit_details_event_type_check CHECK (event_type::text = ANY (ARRAY['LOGIN'::character varying, 'LOGOUT'::character varying, 'REGISTER'::character varying, 'TRANSACTION'::character varying, 'TENANT'::character varying, 'USER'::character varying, 'ROLE'::character varying, 'PERMISSION'::character varying, 'ACQUIRER'::character varying, 'SUBSCRIPTION'::character varying, 'STORE'::character varying, 'ALERT'::character varying, 'DEVICE'::character varying, 'MODEL'::character varying, 'FOLDER'::character varying, 'SCHEDULE'::character varying, 'PACKAGE'::character varying, 'PARAMETER'::character varying, 'REPORT'::character varying, 'MERCHANT'::character varying, 'HEARTBEAT'::character varying, 'DEPLOYMENT'::character varying]::text[]))
);


CREATE TABLE IF NOT EXISTS "bonus_hub_demo".device_details
(
    id uuid NOT NULL,
    acquirer_ids uuid[],
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    is_deleted boolean NOT NULL,
    merchant_id uuid NOT NULL,
    merchant_name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    model_id uuid NOT NULL,
    model_name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    model_logo_url character varying(255) COLLATE pg_catalog."default" NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    fcm_access_token character varying(255) COLLATE pg_catalog."default",
    status character varying(255) COLLATE pg_catalog."default" NOT NULL,
    store_id uuid NOT NULL,
    store_name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    terminal_id character varying(255) COLLATE pg_catalog."default",
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT device_details_pkey PRIMARY KEY (id),
    CONSTRAINT device_details_status_check CHECK (status::text = ANY (ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying, 'BLOCK'::character varying]::text[]))
);

ALTER TABLE "bonus_hub_demo".device_details
ADD COLUMN device_registered_on timestamp(6) without time zone;



CREATE TABLE IF NOT EXISTS "bonus_hub_demo".heart_beat_details
(
    id uuid NOT NULL,
    apn character varying(255) COLLATE pg_catalog."default",
    battery_cycle integer NOT NULL,
    cpu_usage integer NOT NULL,
    ram_usage integer NOT NULL,
    battery_usage integer NOT NULL,
    model character varying(255) COLLATE pg_catalog."default",
    screen_resolution character varying(255) COLLATE pg_catalog."default",
    app_failure_info character varying(255) COLLATE pg_catalog."default",
    app_version character varying(255) COLLATE pg_catalog."default",
    app_release_info character varying(255) COLLATE pg_catalog."default",
    battery_health character varying(255) COLLATE pg_catalog."default",
    battery_status integer NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    current_storage character varying(255) COLLATE pg_catalog."default",
    device_status smallint,
    imei character varying(255) COLLATE pg_catalog."default",
    insert_count bigint NOT NULL,
    ip_address character varying(255) COLLATE pg_catalog."default",
    is_deleted boolean NOT NULL,
    longitude character varying(255) COLLATE pg_catalog."default" NOT NULL,
    latitude character varying(255) COLLATE pg_catalog."default" NOT NULL,
    network_traffic bigint,
    os_version character varying(255) COLLATE pg_catalog."default" NOT NULL,
    phone_number character varying(255) COLLATE pg_catalog."default",
    screen_dim character varying(255) COLLATE pg_catalog."default",
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    signals_strength double precision,
    sim_card_network_operator character varying(255) COLLATE pg_catalog."default",
    sim_card_serial_number character varying(255) COLLATE pg_catalog."default",
    swipe_count bigint NOT NULL,
    tap_count bigint NOT NULL,
    total_storage character varying(255) COLLATE pg_catalog."default",
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT heart_beat_details_pkey PRIMARY KEY (id),
    CONSTRAINT heart_beat_details_device_status_check CHECK (device_status >= 0 AND device_status <= 2)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".merchant_details
(
    id uuid NOT NULL,
    contact_name character varying(255) COLLATE pg_catalog."default",
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    email character varying(255) COLLATE pg_catalog."default",
    is_deleted boolean NOT NULL,
    merchant_given_id character varying(255) COLLATE pg_catalog."default",
    name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    phone character varying(255) COLLATE pg_catalog."default",
    status character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT merchant_details_pkey PRIMARY KEY (id),
    CONSTRAINT merchant_details_status_check CHECK (status::text = ANY (ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying, 'BLOCK'::character varying]::text[]))
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".model_details
(
    id uuid NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    description character varying(255) COLLATE pg_catalog."default",
    is_deleted boolean NOT NULL,
    name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    oem character varying(255) COLLATE pg_catalog."default" NOT NULL,
    model_logo_url character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT model_details_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".parameter_details
(
    id uuid NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    is_deleted boolean NOT NULL,
    merchant_id uuid NOT NULL,
    parameter_info text COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT parameter_details_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".schedule_parameter_details
(
    id uuid NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    is_deleted boolean NOT NULL,
    merchant_id uuid NOT NULL,
    parameter_info text COLLATE pg_catalog."default" NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    status character varying(255) COLLATE pg_catalog."default" NOT NULL,
    store_id uuid NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    valid_from character varying(255) COLLATE pg_catalog."default" NOT NULL,
    valid_up_to character varying(255) COLLATE pg_catalog."default" NOT NULL,
    CONSTRAINT schedule_parameter_details_pkey PRIMARY KEY (id),
    CONSTRAINT schedule_parameter_details_status_check CHECK (status::text = ANY (ARRAY['CREATED'::character varying, 'PENDING'::character varying, 'INPROGRESS'::character varying, 'COMPLETED'::character varying, 'CANCELED'::character varying, 'ACTIVE'::character varying, 'INACTIVE'::character varying]::text[]))
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".store_details
(
    id uuid NOT NULL,
    area character varying(255) COLLATE pg_catalog."default",
    contact_email character varying(255) COLLATE pg_catalog."default",
    contact_name character varying(255) COLLATE pg_catalog."default",
    contact_phone character varying(255) COLLATE pg_catalog."default",
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    heart_beat_time_interval integer,
    is_deleted boolean NOT NULL,
    locality character varying(255) COLLATE pg_catalog."default",
    merchant_id uuid NOT NULL,
    merchant_name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    name character varying(255) COLLATE pg_catalog."default" NOT NULL,
    pin_code character varying(255) COLLATE pg_catalog."default",
    state character varying(255) COLLATE pg_catalog."default",
    status character varying(255) COLLATE pg_catalog."default",
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT store_details_pkey PRIMARY KEY (id),
    CONSTRAINT store_details_status_check CHECK (status::text = ANY (ARRAY['ACTIVE'::character varying, 'INACTIVE'::character varying, 'BLOCK'::character varying]::text[]))
);

-- Constraint: audit_details_event_type_check
ALTER TABLE IF EXISTS "bonus_hub_demo".audit_details DROP CONSTRAINT IF EXISTS audit_details_event_type_check;

ALTER TABLE IF EXISTS "bonus_hub_demo".audit_details
    ADD CONSTRAINT audit_details_event_type_check CHECK (event_type::text = ANY (ARRAY['LOGIN'::character varying, 'LOGOUT'::character varying, 'REGISTER'::character varying, 'TRANSACTION'::character varying, 'TENANT'::character varying, 'USER'::character varying, 'ROLE'::character varying, 'PERMISSION'::character varying, 'ACQUIRER'::character varying, 'SUBSCRIPTION'::character varying, 'STORE'::character varying, 'ALERT'::character varying, 'DEVICE'::character varying, 'MODEL'::character varying, 'FOLDER'::character varying, 'SCHEDULE'::character varying, 'PACKAGE'::character varying, 'PARAMETER'::character varying, 'REPORT'::character varying, 'MERCHANT'::character varying, 'HEARTBEAT'::character varying, 'DEPLOYMENT'::character varying, 'CONFIGFILES'::character varying, 'SCHEDULECONFIGFILES'::character varying, 'POSLOGS'::character varying]::text[]));

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".config_files
(
    id uuid NOT NULL,
    merchant_id uuid NOT NULL,
    config_info text COLLATE pg_catalog."default" NOT NULL,
    is_deleted boolean NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT config_files_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".schedule_config_files
(
    id UUID NOT NULL,
    merchant_id uuid NOT NULL,
    store_id uuid NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    schedule_config_info text COLLATE pg_catalog."default" NOT NULL,
    valid_from character varying(255) COLLATE pg_catalog."default" NOT NULL,
    valid_up_to character varying(255) COLLATE pg_catalog."default" NOT NULL,
    status character varying(255) NOT NULL CHECK (status::text = ANY (ARRAY['CREATED'::character varying::text, 'PENDING'::character varying::text, 'INPROGRESS'::character varying::text, 'COMPLETED'::character varying::text, 'CANCELED'::character varying::text, 'ACTIVE'::character varying::text, 'INACTIVE'::character varying::text])),
    is_deleted boolean NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT schedule_config_files_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".pos_logs
(
    id UUID NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    tid character varying(255) COLLATE pg_catalog."default" NOT NULL,
    mid character varying(255) COLLATE pg_catalog."default" NOT NULL,
    log_information text COLLATE pg_catalog."default" NOT NULL,
    is_deleted boolean NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT pos_logs_pkey PRIMARY KEY (id)
);

CREATE OR REPLACE FUNCTION "bonus_hub_demo".delete_old_rows() RETURNS trigger AS $$
BEGIN
  DELETE FROM "bonus_hub_demo".pos_logs
    WHERE created_ts < now() - INTERVAL '30 days';
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_cleanup
  AFTER INSERT ON "bonus_hub_demo".pos_logs
  EXECUTE FUNCTION delete_old_rows();

-- Constraint: audit_details_event_type_check
ALTER TABLE IF EXISTS "bonus_hub_demo".audit_details DROP CONSTRAINT IF EXISTS audit_details_event_type_check;

ALTER TABLE IF EXISTS "bonus_hub_demo".audit_details
     ADD CONSTRAINT audit_details_event_type_check CHECK (event_type::text = ANY (ARRAY['LOGIN'::character varying, 'LOGOUT'::character varying, 'REGISTER'::character varying, 'TRANSACTION'::character varying, 'TENANT'::character varying, 'USER'::character varying, 'ROLE'::character varying, 'PERMISSION'::character varying, 'ACQUIRER'::character varying, 'SUBSCRIPTION'::character varying, 'STORE'::character varying, 'ALERT'::character varying, 'DEVICE'::character varying, 'MODEL'::character varying, 'FOLDER'::character varying, 'SCHEDULE'::character varying, 'PACKAGE'::character varying, 'PARAMETER'::character varying, 'REPORT'::character varying, 'MERCHANT'::character varying, 'HEARTBEAT'::character varying, 'DEPLOYMENT'::character varying, 'CONFIGFILES'::character varying, 'SCHEDULECONFIGFILES'::character varying, 'POSLOGS'::character varying, 'PACKAGEFILES'::character varying, 'SCHEDULEPACKAGEFILES'::character varying]::text[]));


CREATE TABLE IF NOT EXISTS "bonus_hub_demo".package_files
(
    id uuid NOT NULL,
    merchant_id uuid NOT NULL,
    file_type character varying(255) NOT NULL CHECK (file_type::text = ANY (ARRAY['DASHBOARD_BANNER'::character varying::text, 'DASHBOARD_VIDEO'::character varying::text, 'SCREENSAVER'::character varying::text, 'INTERSTITIAL_AD'::character varying::text, 'POPUP_AD'::character varying::text, 'BANNER_AD'::character varying::text, 'LOGIN_SCREEN'::character varying::text, 'SPLASH_SCREEN'::character varying::text, 'APP_BAR'::character varying::text, 'PACKAGE'::character varying::text, 'FIRMWARE'::character varying::text])),
    list_of_files_data character varying(999999)[] COLLATE pg_catalog."default" NOT NULL,
    is_deleted boolean NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT package_files_pkey PRIMARY KEY (id)
 );

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".schedule_package_files
(
    id UUID NOT NULL,
    merchant_id uuid NOT NULL,
    store_id uuid NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    file_type character varying(255) NOT NULL CHECK (file_type::text = ANY (ARRAY['DASHBOARD_BANNER'::character varying::text, 'DASHBOARD_VIDEO'::character varying::text, 'SCREENSAVER'::character varying::text, 'INTERSTITIAL_AD'::character varying::text, 'POPUP_AD'::character varying::text, 'BANNER_AD'::character varying::text, 'LOGIN_SCREEN'::character varying::text, 'SPLASH_SCREEN'::character varying::text, 'APP_BAR'::character varying::text, 'PACKAGE'::character varying::text, 'FIRMWARE'::character varying::text])),
    installation_type character varying(255) NOT NULL CHECK (installation_type::text = ANY (ARRAY['AUTO'::character varying::text, 'MANUAL'::character varying::text, 'NONE'::character varying::text])),
    list_of_files_data character varying(999999)[] COLLATE pg_catalog."default" NOT NULL,
    valid_from character varying(255) COLLATE pg_catalog."default" NOT NULL,
    valid_up_to character varying(255) COLLATE pg_catalog."default" NOT NULL,
    status character varying(255) NOT NULL CHECK (status::text = ANY (ARRAY['CREATED'::character varying::text, 'PENDING'::character varying::text, 'INPROGRESS'::character varying::text, 'COMPLETED'::character varying::text, 'CANCELED'::character varying::text, 'ACTIVE'::character varying::text, 'INACTIVE'::character varying::text])),
    is_deleted boolean NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT schedule_package_files_pkey PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS "bonus_hub_demo".web_logo_details
(
    id UUID NOT NULL,
    logo_url character varying(255) COLLATE pg_catalog."default" NOT NULL,
    header_background character varying(255) COLLATE pg_catalog."default" NOT NULL,
    header_text_colour character varying(255) COLLATE pg_catalog."default" NOT NULL,
    footer_background character varying(255) COLLATE pg_catalog."default" NOT NULL,
    footer_text_colour character varying(255) COLLATE pg_catalog."default" NOT NULL,
    is_deleted boolean NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    CONSTRAINT web_logo_details_pkey PRIMARY KEY (id)
);

ALTER TABLE "bonus_hub_demo".merchant_details ADD COLUMN max_device_count integer NOT NULL;
ALTER TABLE "bonus_hub_demo".merchant_details ADD COLUMN current_device_count integer NOT NULL;
ALTER TABLE "bonus_hub_demo".merchant_details ADD COLUMN IF NOT EXISTS is_otp_required boolean DEFAULT false;

ALTER TABLE "bonus_hub_demo".store_details ADD COLUMN max_device_count integer NOT NULL;
ALTER TABLE "bonus_hub_demo".store_details ADD COLUMN current_device_count integer NOT NULL;


-- 1. Alter acquirer_tnx_details.address column type
ALTER TABLE IF EXISTS bonus_hub_demo.acquirer_tnx_details
    ALTER COLUMN address TYPE character varying(255);

-- 2. Alter acquirer_tnx_details.city column type
ALTER TABLE IF EXISTS bonus_hub_demo.acquirer_tnx_details
    ALTER COLUMN city TYPE character varying(255);

-- 3. Create common_test table
CREATE TABLE IF NOT EXISTS bonus_hub_demo.common_test
(
    app_id integer NOT NULL,
    CONSTRAINT common_test_pkey PRIMARY KEY (app_id)
);

-- 4. Create device_keys table
CREATE TABLE IF NOT EXISTS bonus_hub_demo.device_keys
(
    key_id bigint GENERATED BY DEFAULT AS IDENTITY,
    device_id character varying(255) COLLATE pg_catalog."default" NOT NULL,
    entered_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    entry_date timestamp(6) without time zone NOT NULL,
    key_alias character varying(255) COLLATE pg_catalog."default" NOT NULL,
    key_content oid NOT NULL,
    key_expiry timestamp(6) without time zone NOT NULL,
    key_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    update_by character varying(255) COLLATE pg_catalog."default",
    updated_date timestamp(6) without time zone,
    CONSTRAINT device_keys_pkey PRIMARY KEY (key_id)
);

-- 5. Alter pos_logs.log_information column type
ALTER TABLE IF EXISTS bonus_hub_demo.pos_logs
    ALTER COLUMN log_information TYPE character varying(255);

-- 6. Create rki_keys_action_status table
CREATE TABLE IF NOT EXISTS bonus_hub_demo.rki_keys_action_status
(
    id uuid NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    is_deleted boolean NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    rki_action_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    status character varying(255) COLLATE pg_catalog."default" NOT NULL,
    CONSTRAINT rki_keys_action_status_pkey PRIMARY KEY (id),
    CONSTRAINT rki_keys_action_status_rki_action_type_check CHECK (rki_action_type::text = ANY (ARRAY['INJECT'::character varying, 'CLEAR'::character varying, 'ROTATE'::character varying, 'INACTIVE'::character varying]::text[])),
    CONSTRAINT rki_keys_action_status_status_check CHECK (status::text = ANY (ARRAY['CREATED'::character varying, 'PENDING'::character varying, 'INPROGRESS'::character varying, 'COMPLETED'::character varying, 'CANCELED'::character varying, 'ACTIVE'::character varying, 'INACTIVE'::character varying, 'FAILED'::character varying]::text[]))
);

-- 7. Create schedule_rki_keys table
CREATE TABLE IF NOT EXISTS bonus_hub_demo.schedule_rki_keys
(
    id uuid NOT NULL,
    created_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    created_ts timestamp(6) without time zone NOT NULL,
    is_deleted boolean NOT NULL,
    updated_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    updated_ts timestamp(6) without time zone NOT NULL,
    merchant_id uuid NOT NULL,
    rki_action_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    serial_number character varying(255) COLLATE pg_catalog."default" NOT NULL,
    status character varying(255) COLLATE pg_catalog."default" NOT NULL,
    store_id uuid NOT NULL,
    valid_from character varying(255) COLLATE pg_catalog."default" NOT NULL,
    valid_up_to character varying(255) COLLATE pg_catalog."default" NOT NULL,
    CONSTRAINT schedule_rki_keys_pkey PRIMARY KEY (id),
    CONSTRAINT schedule_rki_keys_rki_action_type_check CHECK (rki_action_type::text = ANY (ARRAY['INJECT'::character varying, 'CLEAR'::character varying, 'ROTATE'::character varying, 'INACTIVE'::character varying]::text[])),
    CONSTRAINT schedule_rki_keys_status_check CHECK (status::text = ANY (ARRAY['CREATED'::character varying, 'PENDING'::character varying, 'INPROGRESS'::character varying, 'COMPLETED'::character varying, 'CANCELED'::character varying, 'ACTIVE'::character varying, 'INACTIVE'::character varying, 'FAILED'::character varying]::text[]))
);

-- 8. Create server_keys table
CREATE TABLE IF NOT EXISTS bonus_hub_demo.server_keys
(
    id bigint GENERATED BY DEFAULT AS IDENTITY,
    cert_issuer character varying(255) COLLATE pg_catalog."default" NOT NULL,
    cert_issuer_id character varying(255) COLLATE pg_catalog."default" NOT NULL,
    entered_by character varying(255) COLLATE pg_catalog."default" NOT NULL,
    entry_date timestamp(6) without time zone NOT NULL,
    key_alias character varying(255) COLLATE pg_catalog."default" NOT NULL,
    key_content oid NOT NULL,
    key_expiry timestamp(6) without time zone NOT NULL,
    key_type character varying(255) COLLATE pg_catalog."default" NOT NULL,
    update_by character varying(255) COLLATE pg_catalog."default",
    updated_date timestamp(6) without time zone,
    CONSTRAINT server_keys_pkey PRIMARY KEY (id)
);


-- Constraint: audit_details_event_type_check

 ALTER TABLE IF EXISTS bonus_hub_demo.audit_details DROP CONSTRAINT IF EXISTS audit_details_event_type_check;

ALTER TABLE IF EXISTS bonus_hub_demo.audit_details
    ADD CONSTRAINT audit_details_event_type_check CHECK (event_type::text = ANY (ARRAY['LOGIN'::character varying::text, 'LOGOUT'::character varying::text, 'REGISTER'::character varying::text, 'TRANSACTION'::character varying::text, 'TENANT'::character varying::text, 'USER'::character varying::text, 'ROLE'::character varying::text, 'PERMISSION'::character varying::text, 'ACQUIRER'::character varying::text, 'SUBSCRIPTION'::character varying::text, 'STORE'::character varying::text, 'ALERT'::character varying::text, 'DEVICE'::character varying::text, 'MODEL'::character varying::text, 'FOLDER'::character varying::text, 'SCHEDULE'::character varying::text, 'PACKAGE'::character varying::text, 'PARAMETER'::character varying::text, 'REPORT'::character varying::text, 'MERCHANT'::character varying::text, 'HEARTBEAT'::character varying::text, 'DEPLOYMENT'::character varying::text, 'CONFIGFILES'::character varying::text, 'SCHEDULECONFIGFILES'::character varying::text, 'POSLOGS'::character varying::text, 'PACKAGEFILES'::character varying::text, 'SCHEDULEPACKAGEFILES'::character varying, 'SCHEDULERKIKEYS'::character varying::text]));

