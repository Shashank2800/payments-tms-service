package com.ina.gtms.aws.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jboss.logging.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;

import static com.ina.gtms.aws.utils.AmazonS3Utils.generateFilePathAsKey;
import static com.ina.gtms.aws.utils.AmazonS3Utils.generateUrlToFetchFilesFromS3Bucket;
import static com.ina.gtms.aws.utils.AmazonS3Utils.generateFilePathAsKeyToDeleteFromS3Bucket;

@Slf4j
@Service
public class AmazonS3Service extends CommonValidator<Request> {

    @Value("${s3.bucket.name}")
    private String s3BucketName;

    @Value("${aws.region}")
    private String awsRegion;

    private final S3Client s3Client;

    public AmazonS3Service(InaPayMessages messages, S3Client s3Client) {
        super(messages);
        this.s3Client = s3Client;
    }

    /**
     * It will upload and fetch files urls for POS Device
     *
     * @param rootFolderName rootFolderName
     * @param listOfFiles List<MultipartFile>
     * @return it will return list of files urls which are saved in S3 bucket
     */
    public List<String> uploadFilesAndGetListOfUrls(String rootFolderName, List<MultipartFile> listOfFiles){
        log.info("Inside AmazonS3Service ");
        List<String> listOfUrls = listOfFiles
                .stream()
                .map(file -> {
                    try {
                        return uploadFileAndGetUrl(file, rootFolderName);
                    } catch (IOException e) {
                        throw new CommonValidationException(MDC.get("inRefId").toString(),
                                HttpStatus.INTERNAL_SERVER_ERROR + " " + e.getMessage(),new Throwable());
                    }
                }).toList();
        log.info("Generated schedule image info as urls : {}", listOfUrls);
        return listOfUrls;
    }

    /**
     * It will upload the file in the S3 bucket
     *
     * @param file MultipartFile
     * @param rootFolderName rootFolderName
     * @return it will upload a file into S3 bucket and return http url
     */
    public String uploadFileAndGetUrl(MultipartFile file, String rootFolderName) throws IOException {
        log.info("Uploading file in the s3 bucket");
        String contentType = Files.probeContentType(Paths.get(Objects.requireNonNull(file.getOriginalFilename())));
        String key = generateFilePathAsKey(file, contentType, rootFolderName);
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(s3BucketName)
                .key(key)
                .contentType(contentType)
                .build();
        s3Client.putObject(
                putObjectRequest,
                RequestBody.fromBytes(file.getBytes())
        );
        log.info("File is uploaded successfully in the location : {}", key);
        return generateUrlToFetchFilesFromS3Bucket(key, s3BucketName, awsRegion);
    }

    /**
     * It will delete the file from S3 bucket
     *
     * @param rootFolderName rootFolderName
     * @param listOfHttpUrls listOfHttpUrlsAsString
     */
    public void deleteFiles(String rootFolderName, List<String> listOfHttpUrls) {
        log.info("Inside AmazonS3Service to delete the files");
        listOfHttpUrls
                .stream()
                .map(httpUrl -> generateFilePathAsKeyToDeleteFromS3Bucket(rootFolderName, httpUrl))
                .filter(StringUtils::isNotBlank)
                .forEach( key -> {
                    DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                            .bucket(s3BucketName)
                            .key(key)
                            .build();
                    s3Client.deleteObject(deleteObjectRequest);
                    log.info("The file has been deleted successfully from the S3 bucket at: {}", key);
                });
    }

    @Override
    public void evaluate(Request request) throws CommonValidationException {
        //
    }

}
