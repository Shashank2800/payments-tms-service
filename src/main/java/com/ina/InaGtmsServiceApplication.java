package com.ina;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@ComponentScan({"com.ina"})
@EntityScan({"com.ina.common.dao.entity", "com.ina.gtms.entity", "com.ina.common.crypto.entity", "com.ina.gtms.keyauth.entity"})
@EnableJpaRepositories({"com.ina.common.dao", "com.ina.gtms.repository", "com.ina.common.crypto.repository", "com.ina.gtms.keyauth.repository"})
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
@EnableScheduling
public class InaGtmsServiceApplication {

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone("GMT+05:30"));
		SpringApplication.run(InaGtmsServiceApplication.class, args);
	}

	@Bean
	public JavaMailSender javaMailSender() {
		return new JavaMailSenderImpl();
	}

}
