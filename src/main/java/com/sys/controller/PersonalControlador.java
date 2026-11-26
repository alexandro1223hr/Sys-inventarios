package com.sys.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.NoEncontradoException;
import com.sys.interfaces.PersonalInterfaz;
import com.sys.model.Personal;
import com.sys.security.UsuarioAutenticado;

// La gestión del personal es exclusiva del dueño
@RestController
@RequestMapping("/personal")
@PreAuthorize("hasRole('DUENO')")
public class PersonalControlador {

	@Autowired PersonalInterfaz pi;

	@GetMapping
	public List<PersonalDto> listar(@AuthenticationPrincipal UsuarioAutenticado u) {
		return pi.listar(u.sistema()).stream().map(PersonalDto::de).toList();
	}

	@GetMapping("/{idpersonal}")
	public PersonalDto buscar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idpersonal) {
		Personal p = pi.buscar(idpersonal, u.sistema());
		if (p == null) throw new NoEncontradoException("El empleado no existe");
		return PersonalDto.de(p);
	}

	@PostMapping
	public ResponseEntity<PersonalDto> registrar(@AuthenticationPrincipal UsuarioAutenticado u, @RequestBody PersonalRequest r) {
		return ResponseEntity.status(HttpStatus.CREATED).body(PersonalDto.de(pi.registrar(u.sistema(), r.aEntidad())));
	}

	@PutMapping("/{idpersonal}")
	public ResponseEntity<Void> editar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idpersonal, @RequestBody PersonalRequest r) {
		pi.editar(idpersonal, u.sistema(), r.aEntidad());
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/{idpersonal}/contrasena")
	public ResponseEntity<Void> cambiarContrasena(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idpersonal, @RequestBody ContrasenaRequest r) {
		pi.cambiarContrasena(idpersonal, u.sistema(), r.contrasena());
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{idpersonal}")
	public ResponseEntity<Void> eliminar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idpersonal) {
		pi.eliminar(idpersonal, u.sistema());
		return ResponseEntity.noContent().build();
	}
}
