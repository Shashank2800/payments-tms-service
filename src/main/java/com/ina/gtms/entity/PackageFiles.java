package com.ina.gtms.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ina.gtms.model.schedulepackagefiles.FileType;
import com.ina.gtms.model.schedulepackagefiles.FilesData;
import jakarta.persistence.Table;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import jakarta.persistence.Transient;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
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
@NoArgsConstructor(force = true)
@AllArgsConstructor
@SuperBuilder
@Entity
@Table(name = "package_files")
public class PackageFiles extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "merchant_id", nullable = false)
    private UUID merchantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false)
    private FileType fileType;

    @JsonIgnore
    @Column(name = "list_of_files_data", nullable = false, columnDefinition = "character varying(9999999)[]")
    private List<String> listOfFilesData;

    @Transient
    private List<FilesData> filesDataList;

}
