package com.ina.gtms.bulkjob.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import lombok.*;

import java.sql.Timestamp;

@Data
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BulkJobStatus {

    private String jobId;
    private BulkJobType bulkJobType;
    private String status;
    private int total;
    private int processed;
    private int success;
    private int failed;
    private double percentage;
    private String createdBy;
    private Timestamp createdTs;
    private Timestamp completedTs;
    private Object response;

}
