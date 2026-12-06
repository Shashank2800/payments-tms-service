package com.ina.gtms.model.bulkupdates.bulkdevice;

import com.ina.common.model.Request;

import jakarta.persistence.MappedSuperclass;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.URL;

import java.io.Serial;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@MappedSuperclass
@EqualsAndHashCode(callSuper = true)
public class BulkDeviceRequest extends Request {

    @Serial
    private static final long serialVersionUID = 919193031231187075L;

    @Valid
    @NotNull(message = "Bulk device info list cannot be null or empty.")
    private List<BulkDeviceInfo> bulkDeviceInfoList;

    @URL(message = "Frontend base url must be valid url.")
    @NotBlank(message = "Frontend base url cannot be null or empty.")
    private String frontendBaseUrl;

}
