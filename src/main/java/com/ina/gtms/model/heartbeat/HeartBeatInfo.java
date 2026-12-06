package com.ina.gtms.model.heartbeat;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.NoArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@Validated
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HeartBeatInfo  implements Serializable {

    @Serial
    private static final long serialVersionUID = -70094405776546588L;

    @Order(1)
    @NotBlank(message = "Serial number cannot be null or empty.")
    private String serialNumber;

    @Order(3)
    @NotNull(message = "Battery status cannot be null or empty.")
    private int batteryStatus;

    @Order(5)
    @NotBlank(message = "Longitude cannot be null or empty.")
    private String longitude;

    @Order(6)
    @NotBlank(message = "Latitude cannot be null or empty.")
    private String latitude;

    @Order(7)
    @NotNull(message = "Tap count cannot be null or empty.")
    private long tapCount;

    @Order(8)
    @NotNull(message = "Os version cannot be null or empty.")
    private String osVersion;

    @Order(9)
    @NotNull(message = "Insert count cannot be null or empty.")
    private long insertCount;

    @Order(10)
    @NotNull(message = "Swipe count cannot be null or empty.")
    private long swipeCount;

    @Order(11)
    @NotBlank(message = "Sim card serial number cannot be null or empty.")
    private String simCardSerialNumber;

    @Order(12)
    @NotBlank(message = "Sim card network operator cannot be null or empty.")
    private String simCardNetworkOperator;

    @Order(13)
    @NotBlank(message = "Apn cannot be null or empty.")
    private String apn;

    @Order(14)
    @NotBlank(message = "Imei number cannot be null or empty.")
    private String imei;

    @Order(15)
    @NotBlank(message = "Phone number cannot be null or empty.")
    private String phoneNumber;

    @Order(16)
    @NotBlank(message = "Ip address cannot be null or empty.")
    private String ipAddress;

    @Order(17)
    private Double signalsStrength;

    @Order(18)
    @NotBlank(message = "Screen dim cannot be null or empty.")
    private String screenDim;

    @Order(19)
    @NotBlank(message = "Battery health cannot be null or empty.")
    private String batteryHealth;

    @Order(20)
    @NotNull(message = "Battery cycle cannot be null or empty.")
    private Integer batteryCycle;

    @Order(21)
    @NotNull(message = "Network traffic cannot be null or empty.")
    private Long networkTraffic;

    @Order(22)
    @NotNull(message = "Total storage cannot be null or empty.")
    private String totalStorage;

    @Order(23)
    @NotNull(message = "Current storage cannot be null or empty.")
    private String currentStorage;

    @Order(23)
    @NotNull(message = "Cpu usage cannot be null or empty.")
    private Integer cpuUsage;

    @Order(23)
    @NotNull(message = "Ram usage cannot be null or empty.")
    private Integer ramUsage;

    @Order(23)
    @NotNull(message = "Battery usage cannot be null or empty.")
    private Integer batteryUsage;

    @Order(23)
    @NotNull(message = "Model cannot be null or empty.")
    private String model;

    @Order(23)
    @NotNull(message = "Screen resolution cannot be null or empty.")
    private String screenResolution;

    @Order(23)
    @NotNull(message = "App failure info cannot be null or empty.")
    private String appFailureInfo;

    @Order(23)
    @NotNull(message = "App version cannot be null or empty.")
    private String appVersion;

    @Order(24)
    @NotNull(message = "App name cannot be null or empty.")
    private String appName;

    @Order(25)
    @NotNull(message = "App release info cannot be null or empty.")
    private String appReleaseInfo;

    @Order(26)
    @NotNull(message = "Installed apps list cannot be null or empty.")
    private List<@NotNull(message = "Installed app list cannot be null or empty.") InstalledApps> installedAppsList;

}
