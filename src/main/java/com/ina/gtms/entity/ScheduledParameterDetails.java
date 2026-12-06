package com.ina.gtms.entity;

import com.ina.gtms.enums.ScheduleStatus;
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
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@ToString
@Table(name = "schedule_parameter_details")
public class ScheduledParameterDetails extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id",  columnDefinition = "UUID")
    private UUID id;

    @Column(name = "serial_number", nullable = false)
    private String serialNumber;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Column(name = "valid_from", nullable = false)
    private String validFrom;

    @Column(name = "valid_up_to", nullable = false)
    private String validUpTo;

    @Column(name = "parameter_info", nullable = false, columnDefinition = "TEXT")
    private String parameterInfo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ScheduleStatus status;

}
