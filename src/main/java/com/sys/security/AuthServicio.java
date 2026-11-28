package com.sys.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.sys.dto.Dtos.SistemaDto;
import com.sys.dto.Dtos.TokenResponse;
import com.sys.exception.NoEncontradoException;
import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.PersonalInterfaz;
import com.sys.interfaces.SistemasInterfaz;
import com.sys.interfaces.UsuariosInterfaz;
import com.sys.model.Personal;
import com.sys.model.Sistemas;
import com.sys.model.Usuarios;

import java.io.IOException;
import java.security.GeneralSecurityException;
import org.springframework.beans.factory.annotation.Value;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import jakarta.annotation.PostConstruct;

@Service
public class AuthServicio {

	private static final String MALAS = "Correo o contraseña incorrectos";

	@Autowired UsuariosInterfaz ui;
	@Autowired PersonalInterfaz pi;
	@Autowired SistemasInterfaz si;
	@Autowired PasswordEncoder pe;
	@Autowired JwtUtil jwt;
	@Value("${google.client-id}") String googleClientId;


	private String hashFalso;
	private GoogleIdTokenVerifier verificador;

	@PostConstruct
	void iniciar() {
		hashFalso = pe.encode("contrasena-de-relleno");
		verificador = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
				.setAudience(List.of(googleClientId))
				.build();
	}

	/** Dueño o empleado: el correo es único entre ambos (lo garantizan los servicios), así que no hay ambigüedad. */
	public TokenResponse login(String correo, String contrasena) {
		if (correo == null || correo.isBlank() || contrasena == null) throw new BadCredentialsException(MALAS);

		Usuarios u = ui.buscarPorCorreo(correo);
		if (u != null) {
			if (!coincide(contrasena, u.getContrasena())) throw new BadCredentialsException(MALAS);
			return tokenDueno(u);
		}

		Personal p = pi.buscarPorCorreo(correo);
		if (p != null) {
			if (!coincide(contrasena, p.getContrasena())) throw new BadCredentialsException(MALAS);
			Sistemas s = p.getSistema(); // ya viene cargado (JOIN FETCH)
			var ua = new UsuarioAutenticado(p.getCorreo(), "PERSONAL", null, p.getIdpersonal(), s.getIdsistema());
			return new TokenResponse(jwt.generarToken(ua), "PERSONAL", SistemaDto.de(s));
		}

		coincide(contrasena, null); // correo inexistente: misma demora que un login normal
		throw new BadCredentialsException(MALAS);
	}

	/** Registro público de un dueño. Devuelve el token para entrar directo. */
	public TokenResponse registrar(String correo, String contrasena) {
		if (contrasena == null) throw new ReglaNegocioException("La contraseña es obligatoria");
		return tokenDueno(ui.registrar(correo, contrasena));
	}

	/** Emite un token del dueño ligado al sistema elegido (verifica que le pertenezca). */
	public TokenResponse seleccionarSistema(UsuarioAutenticado u, int idsistema) {
		Sistemas s = si.buscar(idsistema, u.usuario());
		if (s == null) throw new NoEncontradoException("El sistema no existe");
		return conSistema(u.correo(), u.usuario(), s);
	}

	// Con un solo sistema entra directo a él; con varios (o ninguno) elige después con /auth/sistema/{id}
	private TokenResponse tokenDueno(Usuarios u) {
		List<Sistemas> sistemas = si.listar(u.getIdusuario());
		if (sistemas.size() == 1) return conSistema(u.getCorreo(), u.getIdusuario(), sistemas.get(0));
		var ua = new UsuarioAutenticado(u.getCorreo(), "DUENO", u.getIdusuario(), null, null);
		return new TokenResponse(jwt.generarToken(ua), "DUENO", null);
	}

	private TokenResponse conSistema(String correo, int idusuario, Sistemas s) {
		var ua = new UsuarioAutenticado(correo, "DUENO", idusuario, null, s.getIdsistema());
		return new TokenResponse(jwt.generarToken(ua), "DUENO", SistemaDto.de(s));
	}

	// Cuentas de Google (sin contraseña) no pueden entrar por aquí. Siempre se hace un matches() para igualar tiempos
	private boolean coincide(String plana, String hash) {
		boolean ok = pe.matches(plana, hash != null ? hash : hashFalso);
		return ok && hash != null;
	}

	public TokenResponse loginConGoogle(String credencial) {
		String correo = correoVerificadoDeGoogle(credencial);

		Usuarios u = ui.buscarPorCorreo(correo);
		if (u != null) return tokenDueno(u);

		Personal p = pi.buscarPorCorreo(correo);
		if (p != null) {
			Sistemas s = p.getSistema();
			var ua = new UsuarioAutenticado(p.getCorreo(), "PERSONAL", null, p.getIdpersonal(), s.getIdsistema());
			return new TokenResponse(jwt.generarToken(ua), "PERSONAL", SistemaDto.de(s));
		}

		return tokenDueno(ui.registrar(correo, null)); // cuenta nueva de Google
	}

	private String correoVerificadoDeGoogle(String credencial) {
		try {
			GoogleIdToken t = (credencial == null || credencial.isBlank()) ? null : verificador.verify(credencial);
			if (t == null || !Boolean.TRUE.equals(t.getPayload().getEmailVerified()))
				throw new BadCredentialsException("No pudimos validar tu cuenta de Google.");
			return t.getPayload().getEmail();
		} catch (GeneralSecurityException | IOException e) {
			throw new BadCredentialsException("No pudimos validar tu cuenta de Google.");
		}
	}
}
