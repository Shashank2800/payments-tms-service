package com.ina.gtms.entity;

import com.ina.gtms.enums.StatusType;

import com.ina.gtms.model.heartbeat.InstalledApps;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Entity
@Table(name = "heart_beat_details")
public class HeartBeatDetails extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "serial_number", nullable = false)
    private String serialNumber;

    @Column(name = "battery_status", nullable = false)
    private Integer batteryStatus;

    @Column(name = "latitude", nullable = false)
    private String longitude;

    @Column(name = "longitude", nullable = false)
    private String latitude;

    @Column(name = "tap_count", nullable = false)
    private Long tapCount;

    @Column(name = "os_version", nullable = false)
    private String osVersion;

    @Column(name = "insert_count", nullable = false)
    private Long insertCount;

    @Column(name = "swipe_count", nullable = false)
    private Long swipeCount;

    @Column(name = "sim_card_serial_number")
    private String simCardSerialNumber;

    @Column(name = "sim_card_network_operator")
    private String simCardNetworkOperator;

    @Column(name = "apn")
    private String apn;

    @Column(name = "phoneNumber")
    private String phoneNumber;

    @Column(name = "imei")
    private String imei;

    @Column(name = "ipAddress")
    private String ipAddress;

    @Column(name = "signals_strength")
    private Double signalsStrength;

    @Column(name = "screen_dim")
    private String screenDim;

    @Column(name = "battery_health")
    private String batteryHealth;

    @Column(name = "battery_cycle")
    private Integer batteryCycle;

    @Column(name = "network_traffic")
    private Long networkTraffic;

    @Column(name = "total_storage")
    private String totalStorage;

    @Column(name = "current_storage")
    private String currentStorage;

    @Column(name = "device_status")
    private StatusType deviceStatus;

    @Column(name = "cpu_usage", nullable = false)
    private Integer cpuUsage;

    @Column(name = "ram_usage", nullable = false)
    private Integer ramUsage;

    @Column(name = "battery_usage", nullable = false)
    private Integer batteryUsage;

    @Column(name = "model", nullable = false)
    private String model;

    @Column(name = "screen_resolution", nullable = false)
    private String screenResolution;

    @Column(name = "app_failure_info", nullable = false)
    private String appFailureInfo;

    @Column(name = "app_version", nullable = false)
    private String appVersion;

    @Column(name = "app_name", nullable = false)
    private String appName;

    @Column(name = "app_release_info", nullable = false)
    private String appReleaseInfo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "installed_apps_list", columnDefinition = "jsonb")
    private List<InstalledApps> installedAppsList;

}
