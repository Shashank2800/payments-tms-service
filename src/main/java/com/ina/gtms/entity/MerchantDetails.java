package com.ina.gtms.entity;

import com.ina.gtms.enums.StatusType;
import jakarta.persistence.Table;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "merchant_details")
@ToString
public class MerchantDetails extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id",  columnDefinition = "UUID")
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "contact_name")
    private String contactName;

    @Column(name = "email")
    private String email;

    @Column(name = "phone")
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusType status;

    @Column(name = "merchant_given_id")
    private String merchantGivenId;

    @Column(name = "max_device_count")
    private Integer maxDeviceCount;

    @Column(name = "current_device_count")
    private Integer currentDeviceCount;

    @Column(name = "max_rki_count")
    private Integer maxRkiCount;

    @Column(name = "current_rki_count")
    private Integer currentRkiCount;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "is_otp_required")
    private Boolean isOtpRequired;

}
