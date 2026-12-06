package com.ina.gtms.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.gtms.enums.MaxDeviceCountRequestStatus;
import com.ina.gtms.enums.ModuleType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@SuperBuilder
@Table(name = "max_device_count_request")
public class MaxDeviceCountRequestDetails extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "module_type", nullable = false)
    private ModuleType moduleType;

    @Column(name = "module_name", nullable = false )
    private String moduleName;

    @Column(name = "current_device_max_count", nullable = false)
    private Integer currentDeviceMaxCount;

    @Column(name = "requested_device_max_count", nullable = false)
    private Integer requestedDeviceMaxCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "max_device_count_request_status", nullable = false)
    private MaxDeviceCountRequestStatus maxDeviceCountRequestStatus;

    @Column(name = "acknowledgement")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private String acknowledgement;

}
