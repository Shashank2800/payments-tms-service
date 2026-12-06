package com.ina.gtms.controller;

import com.ina.common.model.Request;
import com.ina.gtms.model.weblogo.WebLogoAddRequest;
import com.ina.gtms.model.weblogo.WebLogoResponse;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.WebLogoDetailsService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_WEB_LOGO;
import static com.ina.gtms.constants.ApiConstants.WEB_LOGO_ADD;
import static com.ina.gtms.constants.ApiConstants.WEB_LOGO_GET;

@RestController
@RequestMapping(value = {API_ROOT_TMS_WEB_LOGO+"/"})
public class WebLogoDetailsController {

    private final WebLogoDetailsService webLogoDetailsService;

    public WebLogoDetailsController(WebLogoDetailsService webLogoDetailsService) {
        this.webLogoDetailsService = webLogoDetailsService;
    }

    @PostMapping(value = WEB_LOGO_ADD, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Permission("MERCHANT:UPDATE")
    public WebLogoResponse addWebLogoDetails(@RequestPart("data") @Valid WebLogoAddRequest request, @RequestPart(name = "webLogo", required = false) MultipartFile webLogoFile) throws IOException {
        return webLogoDetailsService.addWebLogoDetails(request, webLogoFile);
    }

    @PostMapping(value = WEB_LOGO_GET)
    @Permission("MERCHANT:READ")
    public WebLogoResponse fetchWebLogoDetails(@RequestBody @Valid Request request){
        return webLogoDetailsService.fetchWebLogoDetails(request);
    }

}
