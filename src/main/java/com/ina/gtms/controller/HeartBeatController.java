package com.ina.gtms.controller;

import com.ina.gtms.model.heartbeat.HeartBeatRequest;
import com.ina.gtms.model.heartbeat.HeartBeatResponse;
import com.ina.gtms.service.HeartBeatService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_HEART_BEAT;
import static com.ina.gtms.constants.ApiConstants.HEARTBEAT_CREATE;


@RestController
@RequestMapping(value = {API_ROOT_TMS_HEART_BEAT+"/"})
public class HeartBeatController {

    private final HeartBeatService heartBeatService;

    @Autowired
    public HeartBeatController(HeartBeatService heartBeatService) {
        this.heartBeatService = heartBeatService;
    }

    @PostMapping(HEARTBEAT_CREATE)
    public HeartBeatResponse create(@RequestBody @Valid HeartBeatRequest request) {
        return heartBeatService.heartBeat(request);
    }

}
