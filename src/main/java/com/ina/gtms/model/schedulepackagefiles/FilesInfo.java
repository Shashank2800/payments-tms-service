package com.ina.gtms.model.schedulepackagefiles;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FilesInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9129140031239987076L;

    @NotBlank(message = "File id cannot be null or empty.")
    @UUID
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String fileId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String fileName;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String failedReason;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> listOfSerialNumbers;

}
