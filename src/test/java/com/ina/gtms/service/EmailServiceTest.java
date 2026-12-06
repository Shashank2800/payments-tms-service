package com.ina.gtms.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.spring6.SpringTemplateEngine;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getPushUpdateToAllMerchantsRequest;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.any;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    JavaMailSender emailSender;

    @Mock
    SpringTemplateEngine springTemplateEngine;

    @Mock
    private MimeMessage mimeMessage;

    @Mock
    private MimeMessageHelper mimeMessageHelper;

    EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(springTemplateEngine, "test-host", 123, "test-username", "test-password", "true", "true");
        ReflectionTestUtils.setField(emailService, "emailSender", emailSender);
        ReflectionTestUtils.setField(emailService, "sender","testPerson");
    }

    @Test
    void testSendEmailSuccess() {
        String to = "test@example.com";
        String subject = "Test Subject";
        String text = "Test Email Body";
        lenient().when(emailSender.createMimeMessage()).thenReturn(mimeMessage);
        lenient().when(mimeMessageHelper.getMimeMessage()).thenReturn(mimeMessage);
        emailService.sendEmail(to, subject, text);
        verify(emailSender, times(1)).send(mimeMessage);
        emailService.recover(new MessagingException(), to, subject, text);
        emailService.constructPushUpdateEmailBody("test-username", getPushUpdateToAllMerchantsRequest());
        emailService.constructUserRegistrationEmailBody("test-username", 123456, "https://portal.test");
        emailService.sendEmail("", subject, text);
        verify(springTemplateEngine, times(2)).process(anyString(), any());
    }

}
