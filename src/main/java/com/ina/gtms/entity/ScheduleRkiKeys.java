package com.ina.gtms.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.gtms.enums.RKIActionType;
import com.ina.gtms.enums.ScheduleStatus;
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
@Table(name = "schedule_rki_keys")
public class ScheduleRkiKeys extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", columnDefinition = "UUID")
    private UUID id;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Transient
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String storeName;

    @Column(name = "serial_number", nullable = false)
    private String serialNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "rki_action_type", nullable = false)
    private RKIActionType rkiActionType;

    @Column(name = "valid_from", nullable = false)
    private String validFrom;

    @Column(name = "valid_up_to", nullable = false)
    private String validUpTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ScheduleStatus status;

}
