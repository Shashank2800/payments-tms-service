            package com.ina.gtms.utils;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
public class FcmSenderUtil {

    private FcmSenderUtil() {

    }

    private static final String PROJECT_ID = "ina-tms-sync";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String FCM_URL = "https://fcm.googleapis.com/v1/projects/" + PROJECT_ID + "/messages:send";

    private static final Gson gson = new Gson();

    private static final ExecutorService FCM_ASYNC_EXECUTOR = Executors.newFixedThreadPool(10, r -> {
        Thread t = new Thread(r, "fcm-async-worker");
        t.setDaemon(true);
        return t;
    });

    private static volatile ServiceAccount cachedServiceAccount = null;
    private static volatile String cachedAccessToken = null;
    private static volatile long cachedTokenExpiryEpochSecond = 0;

    public static void pushNotificationToPos(String fcmAccessToken, String scheduledFiles) {
        if (fcmAccessToken == null || fcmAccessToken.isBlank()) {
            return;
        }
        Map<String, String> data = new HashMap<>();
        data.put("type", scheduledFiles + "_UPDATE");
        try {
            FcmSenderUtil.sendPush(fcmAccessToken, data);
            log.info("pos notified successfully for the scheduled files.");
        } catch (Exception exception) {
            log.info("Exception occurred while pushing notification to pos : {}", exception.getMessage(), exception);
        }
    }

    /**
     * Non-blocking asynchronous batch push notification to POS devices.
     */
    public static void pushNotificationToPosAsync(Collection<String> fcmAccessTokens, String scheduledFiles) {
        if (fcmAccessTokens == null || fcmAccessTokens.isEmpty()) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                ServiceAccount sa = getOrLoadServiceAccount();
                String accessToken = getCachedAccessToken(sa);
                Map<String, String> data = Map.of("type", scheduledFiles + "_UPDATE");

                int sentCount = 0;
                for (String fcmToken : fcmAccessTokens) {
                    if (fcmToken != null && !fcmToken.isBlank()) {
                        try {
                            sendFcmMessage(accessToken, fcmToken, data);
                            sentCount++;
                        } catch (Exception ex) {
                            log.warn("Failed to push FCM to token {}: {}", fcmToken, ex.getMessage(), ex);
                        }
                    }
                }
                log.info("Async FCM push completed: {}/{} devices notified for {}",
                        sentCount, fcmAccessTokens.size(), scheduledFiles);
            } catch (Exception e) {
                log.error("Error in async FCM batch push: {}", e.getMessage(), e);
            }
        }, FCM_ASYNC_EXECUTOR);
    }

    // ---------------- MAIN API ----------------
    public static void sendPush(String fcmToken, Map<String, String> data) throws Exception {
        ServiceAccount sa = getOrLoadServiceAccount();
        String accessToken = getCachedAccessToken(sa);
        sendFcmMessage(accessToken, fcmToken, data);
    }

    // ---------------- LOAD JSON (Cached Singleton) ----------------
    private static ServiceAccount getOrLoadServiceAccount() throws IOException {
        if (cachedServiceAccount == null) {
            synchronized (FcmSenderUtil.class) {
                if (cachedServiceAccount == null) {
                    cachedServiceAccount = loadServiceAccount();
                }
            }
        }
        return cachedServiceAccount;
    }

    private static ServiceAccount loadServiceAccount() throws IOException {
        ClassPathResource resource = new ClassPathResource("pos/service-account.json");
        try (InputStream is = resource.getInputStream();
             Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, ServiceAccount.class);
        }
    }

    // ---------------- ACCESS TOKEN (Cached with 50-minute TTL) ----------------
    private static String getCachedAccessToken(ServiceAccount sa) throws Exception {
        long now = Instant.now().getEpochSecond();
        if (cachedAccessToken == null || now >= (cachedTokenExpiryEpochSecond - 300)) {
            synchronized (FcmSenderUtil.class) {
                if (cachedAccessToken == null || now >= (cachedTokenExpiryEpochSecond - 300)) {
                    cachedAccessToken = getAccessToken(sa);
                    cachedTokenExpiryEpochSecond = now + 3500; // Google OAuth token valid for 3600s
                    log.info("Refreshed Google OAuth token for FCM, valid until epoch {}", cachedTokenExpiryEpochSecond);
                }
            }
        }
        return cachedAccessToken;
    }

    private static String getAccessToken(ServiceAccount sa) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException, SignatureException, IOException {
        long now = Instant.now().getEpochSecond();

        Map<String, Object> header = Map.of(
                "alg", "RS256",
                "typ", "JWT"
        );

        Map<String, Object> claims = new HashMap<>();
        claims.put("iss", sa.clientEmail);
        claims.put("scope", "https://www.googleapis.com/auth/firebase.messaging");
        claims.put("aud", TOKEN_URL);
        claims.put("iat", now);
        claims.put("exp", now + 3600);

        String jwtHeader = base64Url(gson.toJson(header));
        String jwtPayload = base64Url(gson.toJson(claims));
        String jwtToSign = jwtHeader + "." + jwtPayload;

        String signature = sign(jwtToSign, sa.privateKey);
        String jwt = jwtToSign + "." + signature;

        String body = "grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer"
                + "&assertion=" + jwt;
        URI uri = URI.create(TOKEN_URL);
        HttpURLConnection conn =
                (HttpURLConnection) uri.toURL().openConnection();

        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }

        String response = read(conn);
        Map<?, ?> json = gson.fromJson(response, Map.class);

        return (String) json.get("access_token");
    }

    // ---------------- SEND FCM ----------------
    private static void sendFcmMessage(String accessToken, String token, Map<String, String> data) throws Exception {
        Map<String, Object> payload = Map.of(
                "message", Map.of(
                        "token", token,
                        "android", Map.of(
                                "priority", "HIGH"
                        ),
                        "data", data
                )
        );

        URI uri = URI.create(FCM_URL);
        HttpURLConnection conn =
                (HttpURLConnection) uri.toURL().openConnection();

        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Authorization", "Bearer " + accessToken);
        conn.setRequestProperty("Content-Type", "application/json");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(gson.toJson(payload).getBytes(StandardCharsets.UTF_8));
        }
        log.info(read(conn));
    }

    // ---------------- HELPERS ----------------
    private static String sign(String data, String privateKeyPem) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException, SignatureException {
        privateKeyPem = privateKeyPem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");

        byte[] keyBytes = Base64.getDecoder().decode(privateKeyPem);

        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        PrivateKey privateKey =
                KeyFactory.getInstance("RSA").generatePrivate(spec);

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(privateKey);
        sig.update(data.getBytes(StandardCharsets.UTF_8));

        return base64Url(sig.sign());
    }

    private static String base64Url(String str) {
        return base64Url(str.getBytes(StandardCharsets.UTF_8));
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String read(HttpURLConnection conn) throws IOException {
        InputStream is = conn.getResponseCode() < 400
                ? conn.getInputStream()
                : conn.getErrorStream();

        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    // ---------------- MODEL ----------------
    static class ServiceAccount {
        @SerializedName("client_email")
        String clientEmail;

        @SerializedName("private_key")
        String privateKey;
    }
}
