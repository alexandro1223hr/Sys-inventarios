package com.sys;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync // los correos de alerta se envían en segundo plano
public class SysInventariosApplication {

	public static void main(String[] args) {
		SpringApplication.run(SysInventariosApplication.class, args);
	}

}
