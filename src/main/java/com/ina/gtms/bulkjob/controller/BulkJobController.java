package com.ina.gtms.bulkjob.controller;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.model.GetBulkJobStatusRequest;
import com.ina.gtms.bulkjob.service.BulkJobService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_BULK_JOB;

@RestController
@RequestMapping(API_ROOT_TMS_BULK_JOB + "/")
public class BulkJobController {

    private final BulkJobService bulkJobService;

    @Autowired
    public BulkJobController(BulkJobService bulkJobService) {
        this.bulkJobService = bulkJobService;
    }

    @PostMapping("getBulkJobStatus")
    public BulkJobStatusResponse getBulkJobStatus(@RequestBody GetBulkJobStatusRequest request){
        return bulkJobService.getBulkJobStatus(request);
    }

}
