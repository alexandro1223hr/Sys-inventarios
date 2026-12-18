package com.sys.alertas;

/** Envía correos. Hoy por SMTP; si mañana se usa otra vía (Resend, Brevo...), solo cambia la implementación. */
public interface CorreoServicio {

	/** No lanza excepciones: si el correo falla, se registra en el log y la operación sigue. */
	void enviar(String para, String asunto, String html);
}
