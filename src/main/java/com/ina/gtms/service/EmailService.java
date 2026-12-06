package com.ina.gtms.service;

import com.ina.gtms.model.merchant.PushUpdateToAllMerchantsRequest;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

@Slf4j
@Service
public class EmailService {

    private final JavaMailSender emailSender;

    private final SpringTemplateEngine springTemplateEngine;

    @Value("${sender.email}")
    private String sender;

    @Autowired
    public EmailService(
            SpringTemplateEngine springTemplateEngine,
            @Value("${spring.mail.host}") String host,
            @Value("${spring.mail.port}") int port,
            @Value("${spring.mail.username}") String username,
            @Value("${spring.mail.password}") String password,
            @Value("${spring.mail.properties.mail.smtp.auth}") String smtpAuth,
            @Value("${spring.mail.properties.mail.smtp.starttls.enable}") String starttlsEnable
    ) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.smtp.auth", smtpAuth);
        props.put("mail.smtp.starttls.enable", starttlsEnable);

        this.emailSender = mailSender;
        this.springTemplateEngine = springTemplateEngine;
    }

    @Retryable(
            retryFor = { MessagingException.class, MailException.class },
            maxAttempts = 10,
            backoff = @Backoff(delay = 5000, multiplier = 2, maxDelay = 60000, random = true)
    )
    public void sendEmail(String to, String subject, String text){
            MimeMessage message = emailSender.createMimeMessage();
            try {
                MimeMessageHelper helper = new MimeMessageHelper(message, true);

                helper.setFrom(sender);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(text, true);
            } catch (MessagingException exception){
                log.error("An exception is occurred due to {} ", exception.getMessage());
            }
            emailSender.send(message);
            log.info("An Email sent to {}", to);
    }

    @Recover
    public void recover(MessagingException exception, String to, String subject, String text) {
        log.error("Failed to send email to {} after 10 attempts, due to {}", to, exception.getMessage());
    }

    public String constructPushUpdateEmailBody(String userName, PushUpdateToAllMerchantsRequest request) {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.systemDefault());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(
                "yyyy-MM-dd HH:mm:ss VV '(UTC'XXX')'"
        );
        DateTimeFormatter requestFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");
        ZonedDateTime fromDate = LocalDateTime.parse(request.getValidFromDate(), requestFormatter).atZone(ZoneId.systemDefault());
        ZonedDateTime toDate = LocalDateTime.parse(request.getValidUpToDate(), requestFormatter).atZone(ZoneId.systemDefault());
        Context context = new Context();
        context.setVariable("username", userName);
        context.setVariable("body", request.getBody());
        context.setVariable("fromDate", fromDate.format(formatter));
        context.setVariable("toDate", toDate.format(formatter));
        context.setVariable("currentDate", now.format(formatter));
        return springTemplateEngine.process("tms-portal-update-email", context);
    }

    /**
     * Constructs a new user login details
     *
     * @param userName The name of the user who registered.
     * @param password The password of new user auto generated
     * @return The body of the email as an HTML string.
     */
    public String constructUserRegistrationEmailBody(String userName, int password, String portalUrl) {
        Context context = new Context();
        context.setVariable("userName", userName);
        context.setVariable("password", password);
        context.setVariable("portalUrl", portalUrl);

        return springTemplateEngine.process("user-registration-details", context);
    }

}
