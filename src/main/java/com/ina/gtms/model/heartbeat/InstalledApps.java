package com.ina.gtms.model.heartbeat;


import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InstalledApps implements Serializable {

    @Serial
    private static final long serialVersionUID = 70094405776586888L;

    @NotBlank(message = "App name cannot be null or empty.")
    private String appName;

    @NotBlank(message = "App size cannot be null or empty.")
    private String appSize;

    @NotBlank(message = "App type cannot be null or empty.")
    private String appType;

    @NotBlank(message = "App version cannot be null or empty.")
    private String appVersion;

    @NotBlank(message = "Installed date cannot be null or empty.")
    private String installedDate;

    @NotBlank(message = "Package name cannot be null or empty.")
    private String packageName;

    @NotBlank(message = "Build number cannot be null or empty.")
    private String buildNumber;

}
