package com.ina.gtms.entity;

import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.sql.Timestamp;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "acquirer_tnx_details")
public class AcquirerTnxDetails {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "pp_name", nullable = false)
    private String ppName;

    @Column(name = "pp_base_url", nullable = false)
    private String ppBaseUrl;

    @Column(name = "pp_id")
    private int ppId;

    @Column(name = "pp_mw_requester_id")
    private String ppMwRequesterId;

    @Column(name = "service_data_protocol", nullable = false)
    private String serviceDataProtocol;

    @Column(name = "service_auth_type", nullable = false)
    private String serviceAuthType;

    @Column(name = "service_auth_enabled", nullable = false)
    private Boolean serviceAuthEnabled;

    @Column(name = "connectivity_type", nullable = false)
    private String connectivityType;

    @Column(name = "pin_trans_required", nullable = false)
    private int pinTransRequired;

    @Column(name = "data_enc_required", nullable = false)
    private int dataEncRequired;

    @Column(name = "mac_check_required", nullable = false)
    private int macCheckRequired;

    @Column(name = "address")
    private String address;

    @Column(name = "city")
    private String city;

    @Column(name = "state")
    private String state;

    @Column(name = "country")
    private String country;

    @Column(name = "pin_code")
    private String pinCode;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "entered_by", nullable = false)
    private String enteredBy;

    @Column(name = "entered_date", nullable = false)
    private Timestamp enteredDate;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_date")
    private Timestamp updatedDate;

}
