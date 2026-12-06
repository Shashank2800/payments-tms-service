package com.ina.gtms.aws.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import static com.ina.gtms.constants.ApiConstants.SUFFIX;

@Slf4j
public class AmazonS3Utils {

    private AmazonS3Utils() {
    }

    /**
     * It will generate a specific path or directory as a Key
     *
     * @param file MultipartFile
     * @param contentType String
     * @param rootFolderName rootFolderName
     * @return it will return a key object used in the PutObjectRequest
     */
    public static String generateFilePathAsKey(MultipartFile file, String contentType, String rootFolderName){
        log.info("Generating file path ");
        String fileType = "";
        if (contentType != null && contentType.startsWith("image/")) {
            fileType = "images";
        } else if (contentType != null && contentType.startsWith("video/")) {
            fileType = "videos";
        } else {
            fileType = "files";
        }
        return rootFolderName + SUFFIX + fileType + SUFFIX + file.getOriginalFilename();
    }

    /**
     * It will generate http url link based on the bucket name and aws region
     *
     * @param key key
     * @param s3BucketName s3BucketName
     * @param awsRegion awsRegion
     * @return it will return http url link to fetch the file from s3 bucket
     */
    public static String generateUrlToFetchFilesFromS3Bucket(String key,String s3BucketName, String awsRegion ) {
        return "https://" + s3BucketName + ".s3." + awsRegion + ".amazonaws.com/" + key;
    }

    /**
     * It will generate a file path as a Key to delete from s3 bucket
     *
     * @param rootFolderName rootFolderName
     * @param httpUrl httpUrl
     * @return it will return a key object used in the DeleteObjectRequest
     */
    public static String generateFilePathAsKeyToDeleteFromS3Bucket(String rootFolderName, String httpUrl){
        int index = httpUrl.indexOf(rootFolderName);
        return (index != -1) ? httpUrl.substring(index) : "";
    }

}
