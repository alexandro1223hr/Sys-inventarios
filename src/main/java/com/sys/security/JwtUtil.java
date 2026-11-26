package com.sys.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;

@Component
public class JwtUtil {

	@Value("${jwt.secret}")
	private String secret;

	@Value("${jwt.expiration-ms}")
	private long expirationMs;

	private SecretKey key;

	// Falla al arrancar (y no en el primer login) si la clave es débil
	@PostConstruct
	void iniciar() {
		byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) throw new IllegalStateException("jwt.secret debe tener al menos 32 caracteres");
		key = Keys.hmacShaKeyFor(bytes);
	}

	public String generarToken(UsuarioAutenticado u) {
		Date ahora = new Date();
		return Jwts.builder()
				.subject(u.correo())
				.claim("tipo", u.tipo())
				.claim("idusuario", u.idusuario())     // un valor null no se escribe en el token
				.claim("idpersonal", u.idpersonal())
				.claim("idsistema", u.idsistema())
				.issuedAt(ahora)
				.expiration(new Date(ahora.getTime() + expirationMs))
				.signWith(key)
				.compact();
	}

	/** Devuelve la identidad del token, o null si es inválido, está vencido o fue alterado. */
	public UsuarioAutenticado leer(String token) {
		try {
			Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
			String tipo = c.get("tipo", String.class);
			Integer idusuario = c.get("idusuario", Integer.class);
			Integer idpersonal = c.get("idpersonal", Integer.class);
			Integer idsistema = c.get("idsistema", Integer.class);

			boolean dueno = "DUENO".equals(tipo) && idusuario != null;
			boolean personal = "PERSONAL".equals(tipo) && idpersonal != null && idsistema != null;
			if (!dueno && !personal) return null;
			return new UsuarioAutenticado(c.getSubject(), tipo, idusuario, idpersonal, idsistema);
		} catch (JwtException | IllegalArgumentException e) {
			return null;
		}
	}
}
