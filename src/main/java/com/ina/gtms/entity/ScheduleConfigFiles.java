package com.ina.gtms.entity;

import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import jakarta.persistence.Table;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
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
@Table(name = "schedule_config_files")
public class ScheduleConfigFiles extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", columnDefinition = "UUID")
    private UUID id;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(name = "serial_number", nullable = false)
    private String serialNumber;

    @Column(name = "schedule_config_info", nullable = false, columnDefinition = "TEXT")
    private String scheduleConfigInfo;

    @Column(name = "valid_from", nullable = false)
    private String validFrom;

    @Column(name = "valid_up_to", nullable = false)
    private String validUpTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ScheduleConfigFilesStatus status;

}
