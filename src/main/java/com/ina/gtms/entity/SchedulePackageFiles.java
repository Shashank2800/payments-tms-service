package com.ina.gtms.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.model.schedulepackagefiles.FileType;
import com.ina.gtms.model.schedulepackagefiles.FilesData;
import com.ina.gtms.model.schedulepackagefiles.InstallationType;
import jakarta.persistence.Table;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@SuperBuilder
@Table(name = "schedule_package_files")
public class SchedulePackageFiles extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", columnDefinition = "UUID")
    private UUID id;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Column(name = "serial_number", nullable = false)
    private String serialNumber;

    @Column(name = "store_id", nullable = false)
    private UUID storeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false)
    private FileType fileType;

    @Enumerated(EnumType.STRING)
    @Column(name = "installation_type", nullable = false)
    private InstallationType installationType;

    @JsonIgnore
    @Column(name = "list_of_files_data", nullable = false, columnDefinition = "character varying(9999999)[]")
    private List<String> listOfFilesData;

    @Transient
    private List<FilesData> filesDataList;

    @Column(name = "valid_from", nullable = false)
    private String validFrom;

    @Column(name = "valid_up_to", nullable = false)
    private String validUpTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SchedulePackageFilesStatus status;

}
