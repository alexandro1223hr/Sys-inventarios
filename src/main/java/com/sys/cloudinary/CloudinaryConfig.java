package com.sys.cloudinary;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Configuration
public class CloudinaryConfig {

	// Las credenciales vienen de variables de entorno (ver application.properties), nunca del código
	@Bean
	public Cloudinary cloudinary(@Value("${cloudinary.cloud-name}") String cloud,
			@Value("${cloudinary.api-key}") String apiKey,
			@Value("${cloudinary.api-secret}") String apiSecret) {
		return new Cloudinary(ObjectUtils.asMap(
				"cloud_name", cloud,
				"api_key", apiKey,
				"api_secret", apiSecret,
				"secure", true));
	}
}