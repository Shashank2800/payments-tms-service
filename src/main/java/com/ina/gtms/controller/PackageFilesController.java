package com.ina.gtms.controller;

import com.ina.common.model.Request;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.model.packagefiles.PackageFilesCreateRequest;
import com.ina.gtms.model.packagefiles.PackageFilesResponse;
import com.ina.gtms.model.packagefiles.PackageFilesUpdateRequest;
import com.ina.gtms.model.packagefiles.PackageFilesIndividualDeleteRequest;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.PackageFilesService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_PACKAGE_FILES;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_CREATE;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_GET_BY_ID;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_UPDATE;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_DELETE;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_GET_BY_MERCHANT_ID;
import static com.ina.gtms.constants.ApiConstants.PACKAGE_FILES_INDIVIDUAL_DELETE;

@RestController
@RequestMapping(API_ROOT_TMS_PACKAGE_FILES + "/")
public class PackageFilesController {

    private final PackageFilesService packageFilesService;

    @Autowired
    public PackageFilesController(PackageFilesService packageFilesService) {
        this.packageFilesService = packageFilesService;
    }

    @PostMapping(value = PACKAGE_FILES_CREATE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Permission("MERCHANT:CREATE")
    public PackageFilesResponse addPackageFiles(@RequestPart("data") @Valid PackageFilesCreateRequest request, @RequestPart("listOfFiles") List<MultipartFile> listOfFiles) {
        return packageFilesService.addPackageFiles(request, listOfFiles);
    }

    @PostMapping(PACKAGE_FILES_GET_BY_ID)
    @Permission("MERCHANT:READ")
    public PackageFilesResponse fetchPackageFilesById(@RequestBody @Valid GetRequest request){
        return packageFilesService.fetchPackageFilesById(request);
    }

    @PostMapping(value = PACKAGE_FILES_UPDATE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Permission("MERCHANT:UPDATE")
    public PackageFilesResponse updatePackageFiles(@RequestPart("data") @Valid PackageFilesUpdateRequest request, @RequestPart("listOfFiles") List<MultipartFile> listOfFiles) {
        return packageFilesService.updatePackageFiles(request, listOfFiles);
    }

    @PostMapping(PACKAGE_FILES_DELETE)
    @Permission("MERCHANT:DELETE")
    public PackageFilesResponse deletePackageFiles(@RequestBody @Valid CommonDeleteRequest request){
        return packageFilesService.deletePackageFiles(request);
    }

    @PostMapping(PACKAGE_FILES_GET_ALL)
    @Permission("MERCHANT:READ")
    public PackageFilesResponse fetchAllPackageFiles(@RequestBody @Valid Request request){
        return packageFilesService.fetchAllPackageFiles(request);
    }

    @PostMapping(PACKAGE_FILES_GET_BY_MERCHANT_ID)
    @Permission("MERCHANT:READ")
    public PackageFilesResponse fetchPackageFilesByMerchantId(@RequestBody @Valid GetRequest request){
        return packageFilesService.fetchPackageFilesByMerchantId(request);
    }

    @PostMapping(PACKAGE_FILES_INDIVIDUAL_DELETE)
    @Permission("MERCHANT:DELETE")
    public PackageFilesResponse deleteIndividualPackageFiles(@RequestBody @Valid PackageFilesIndividualDeleteRequest request){
        return packageFilesService.deleteIndividualPackageFiles(request);
    }

}
