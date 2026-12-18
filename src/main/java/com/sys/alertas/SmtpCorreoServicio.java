package com.sys.alertas;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
public class SmtpCorreoServicio implements CorreoServicio {

	private static final Logger log = LoggerFactory.getLogger(SmtpCorreoServicio.class);

	private final JavaMailSender mail;
	private final String usuario;
	private final String nombreRemitente;

	public SmtpCorreoServicio(JavaMailSender mail,
			@Value("${spring.mail.username:}") String usuario,
			@Value("${alertas.correo.remitente-nombre:CuadraStock}") String nombreRemitente) {
		this.mail = mail;
		this.usuario = usuario;
		this.nombreRemitente = nombreRemitente;
	}

	@Override
	public void enviar(String para, String asunto, String html) {
		if (usuario == null || usuario.isBlank()) {
			log.info("Correo no configurado (MAIL_USERNAME vacío): no se envía \"{}\" a {}", asunto, para);
			return;
		}
		try {
			MimeMessage m = mail.createMimeMessage();
			MimeMessageHelper h = new MimeMessageHelper(m, false, "UTF-8");
			// Gmail exige que el remitente sea la misma cuenta con la que se inicia sesión
			h.setFrom(usuario, nombreRemitente);
			h.setTo(para);
			h.setSubject(asunto);
			h.setText(html, true);
			mail.send(m);
			log.info("Correo enviado a {}: {}", para, asunto);
		} catch (Exception e) {
			log.warn("No se pudo enviar el correo a {}: {}", para, e.getMessage());
		}
	}
}
