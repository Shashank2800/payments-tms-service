package com.ina.gtms.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ina.gtms.enums.StatusType;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Transient;
import jakarta.persistence.EnumType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor(force = true)
@AllArgsConstructor
@SuperBuilder
@Entity
@ToString
@Table(name = "device_details")
public class DeviceDetails extends CommonBaseEntity {

      @Id
      @GeneratedValue
      @UuidGenerator(style = UuidGenerator.Style.TIME)
      private UUID id;

      @Column(name = "serial_number", nullable = false)
      private String serialNumber;

      @JsonIgnore
      @Column(name = "fcm_access_token")
      private String fcmAccessToken;

      @JsonIgnore
      @Column(name = "device_registered_on")
      private Timestamp deviceRegisteredOn;

      @Column(name = "model_name", nullable = false)
      private String modelName;

      @Column(name = "model_id", nullable = false)
      private UUID modelId;

      @Column(name = "model_logo_url", nullable = false)
      private String modelLogoUrl;

      @Column(name = "store_id", nullable = false)
      private UUID storeId;

      @Column(name = "store_name", nullable = false)
      private String storeName;

      @Column(name = "terminal_id")
      private String terminalId;

      @Enumerated(EnumType.STRING)
      @Column(name = "status", nullable = false)
      private StatusType status;

      @Column(name = "merchant_name", nullable = false)
      private String merchantName;

      @Column(name = "merchant_id", nullable = false)
      private UUID merchantId;

      @Column(name = "acquirer_ids")
      private List<UUID> acquirerIds;

      @Transient
      private Boolean isDeviceOnline;

}
