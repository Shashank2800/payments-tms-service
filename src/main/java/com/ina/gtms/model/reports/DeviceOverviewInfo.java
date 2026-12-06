package com.ina.gtms.model.reports;

import com.ina.gtms.enums.TerminalOnlineStatus;
import com.ina.gtms.model.heartbeat.InstalledApps;
import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class DeviceOverviewInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9139143031231187075L;

    private String totalStorage;

    private String currentStorage;

    private Integer batteryStatus;

    private String longitude;

    private String latitude;

    private Double totalTraffic;

    private Map<String, Long> activityGraph;

    private Map<String, Double> trafficGraph;

    private Map<String, Long> swipeGraph;

    private Map<String, Long> insertGraph;

    private Map<String, Long> tapGraph;

    private Map<String, Double> signalGraph;

    private String serialNumber;

    private Timestamp terminalCreationTime;

    private Timestamp lastBootTime;

    private String simCardSerialNumber;

    private String phoneNumber;

    private String networkOperator;

    private String apn;

    private String imei;

    private String ipConfig;

    private Boolean batteryRedAlert;

    private Boolean batteryYellowAlert;

    private String batteryHealth;

    private Integer batteryCycle;

    private String screenDim;

    private Integer cpuUsage;

    private Integer ramUsage;

    private Integer batteryUsage;

    private String model;

    private String screenResolution;

    private String appFailureInfo;

    private String appVersion;

    private String appName;

    private String appReleaseInfo;

    private List<InstalledApps> installedAppsList;

    private TerminalOnlineStatus onlineStatus;

}
