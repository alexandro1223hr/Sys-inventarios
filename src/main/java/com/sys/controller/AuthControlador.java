package com.sys.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.interfaces.PermisosInterfaz;
import com.sys.security.AuthServicio;
import com.sys.security.UsuarioAutenticado;

@RestController
@RequestMapping("/auth")
public class AuthControlador {

	@Autowired AuthServicio auth;
	@Autowired PermisosInterfaz pi;

	// Público. Dueño o empleado: el servidor distingue por el correo
	@PostMapping("/login")
	public TokenResponse login(@RequestBody LoginRequest r) {
		return auth.login(r.correo(), r.contrasena());
	}

	// Público. Registra un dueño y devuelve su token
	@PostMapping("/registro")
	public ResponseEntity<TokenResponse> registro(@RequestBody CuentaRequest r) {
		return ResponseEntity.status(HttpStatus.CREATED).body(auth.registrar(r.correo(), r.contrasena()));
	}

	// El dueño con varios sistemas elige con cuál trabajar: devuelve un token nuevo ligado a ese sistema
	@PostMapping("/sistema/{idsistema}")
	@PreAuthorize("hasRole('DUENO')")
	public TokenResponse seleccionarSistema(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idsistema) {
		return auth.seleccionarSistema(u, idsistema);
	}

	// Quién soy y, si es personal, qué puede hacer en cada módulo (para armar el menú)
	@GetMapping("/yo")
	public YoDto yo(@AuthenticationPrincipal UsuarioAutenticado u) {
		List<PermisoDto> permisos = u.esDueno()
				? List.of()
				: pi.listarPorPersonal(u.idpersonal(), u.sistema()).stream().map(PermisoDto::de).toList();
		return new YoDto(u.correo(), u.tipo(), u.idusuario(), u.idpersonal(), u.idsistema(), permisos);
	}

	// Público. El frontend envía el ID token que le dio Google
	@PostMapping("/google")
	public TokenResponse google(@RequestBody GoogleRequest r) {
		return auth.loginConGoogle(r.credencial());
	}
}
