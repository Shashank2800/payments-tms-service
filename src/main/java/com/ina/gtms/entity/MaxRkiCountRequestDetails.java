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
@Table(name = "max_rki_count_request")
public class MaxRkiCountRequestDetails extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Column(name = "module_name", nullable = false )
    private String moduleName;

    @Enumerated(EnumType.STRING)
    @Column(name = "module_type", nullable = false)
    private ModuleType moduleType;

    @Column(name = "requested_rki_max_count", nullable = false)
    private Integer requestedRkiMaxCount;

    @Column(name = "current_rki_max_count", nullable = false)
    private Integer currentRkiMaxCount;

    @Column(name = "acknowledgement")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private String acknowledgement;

    @Enumerated(EnumType.STRING)
    @Column(name = "max_rki_count_request_status", nullable = false)
    private MaxDeviceCountRequestStatus maxRkiCountRequestStatus;

}

