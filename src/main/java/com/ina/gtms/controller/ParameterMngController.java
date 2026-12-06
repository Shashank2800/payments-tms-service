package com.ina.gtms.controller;

import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.parameter.ParameterGetMerchantAssociatedParameterRequest;
import com.ina.gtms.model.parameter.ParameterGetAllRequest;
import com.ina.gtms.model.parameter.ParameterCreateRequest;
import com.ina.gtms.model.parameter.ParameterGetRequest;
import com.ina.gtms.model.parameter.ParameterRequest;
import com.ina.gtms.model.parameter.ParameterResponse;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ParameterMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.CREATE_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.SELECT_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.DELETE_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.UPDATE_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_PARAMETERS;
import static com.ina.gtms.constants.ApiConstants.GET_MERCHANT_ASSOCIATED_PARAMETERS;

@RestController
@RequestMapping(value = {API_ROOT_TMS_PARAMETER+"/"})
public class ParameterMngController {

    private final ParameterMngService parameterMngService;

    @Autowired
    public ParameterMngController(ParameterMngService parameterMngService) {
        this.parameterMngService = parameterMngService;
    }

    @PostMapping(CREATE_PARAMETER)
    @Permission("MERCHANT:CREATE")
    public ParameterResponse createParameter(@RequestBody @Valid ParameterCreateRequest request) {
        return parameterMngService.parameterCreate(request);
    }

    @PostMapping(SELECT_PARAMETER)
    @Permission("MERCHANT:READ")
    public ParameterResponse getParameter(@RequestBody @Valid ParameterGetRequest request) {
        return parameterMngService.getParameter(request);
    }

    @PostMapping(UPDATE_PARAMETER)
    @Permission("MERCHANT:UPDATE")
    public ParameterResponse updateParameter(@RequestBody @Valid ParameterRequest request) {
        return parameterMngService.updateParameter(request);
    }

    @PostMapping(DELETE_PARAMETER)
    @Permission("MERCHANT:DELETE")
    public ParameterResponse deleteParameter(@RequestBody @Valid CommonDeleteRequest request) {
        return parameterMngService.deleteParameter(request);
    }

    @PostMapping(GET_ALL_PARAMETERS)
    @Permission("MERCHANT:READ")
    public ParameterResponse getAllParameters(@RequestBody @Valid ParameterGetAllRequest request) {
        return parameterMngService.getAllParameters(request);
    }

    @PostMapping(GET_MERCHANT_ASSOCIATED_PARAMETERS)
    @Permission("MERCHANT:READ")
    public ParameterResponse getParametersByMerchant(@RequestBody @Valid ParameterGetMerchantAssociatedParameterRequest request) {
        return parameterMngService.getParametersByMerchant(request);
    }
}
