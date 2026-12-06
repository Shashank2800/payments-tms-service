package com.ina.gtms.entity;

import jakarta.persistence.Table;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "web_logo_details")
public class WebLogoDetails extends CommonBaseEntity {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    @Column(name = "id", columnDefinition = "UUID")
    private UUID id;

    @Column(name = "logo_url", nullable = false)
    private String logoUrl;

    @Column(name = "header_background", nullable = false)
    private String headerBackground;

    @Column(name = "header_text_colour", nullable = false)
    private String headerTextColour;

    @Column(name = "footer_background", nullable = false)
    private String footerBackground;

    @Column(name = "footer_text_colour", nullable = false)
    private String footerTextColour;

}
