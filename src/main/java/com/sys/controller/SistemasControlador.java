package com.sys.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.SistemaDto;
import com.sys.exception.NoEncontradoException;
import com.sys.interfaces.SistemasInterfaz;
import com.sys.model.Sistemas;
import com.sys.security.UsuarioAutenticado;

@RestController
@RequestMapping("/sistemas")
public class SistemasControlador {

	@Autowired SistemasInterfaz si;

	@GetMapping
	@PreAuthorize("hasRole('DUENO')")
	public List<SistemaDto> listar(@AuthenticationPrincipal UsuarioAutenticado u) {
		return si.listar(u.usuario()).stream().map(SistemaDto::de).toList();
	}

	// Datos del sistema con el que se está trabajando (colores y logo para la interfaz). Dueño y personal
	@GetMapping("/actual")
	public SistemaDto actual(@AuthenticationPrincipal UsuarioAutenticado u) {
		Sistemas s = u.esDueno() ? si.buscar(u.sistema(), u.usuario()) : si.buscarActual(u.sistema());
		if (s == null) throw new NoEncontradoException("El sistema no existe");
		return SistemaDto.de(s);
	}

	@GetMapping("/{idsistema}")
	@PreAuthorize("hasRole('DUENO')")
	public SistemaDto buscar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idsistema) {
		Sistemas s = si.buscar(idsistema, u.usuario());
		if (s == null) throw new NoEncontradoException("El sistema no existe");
		return SistemaDto.de(s);
	}

	// Crea el sistema con sus módulos y campos predefinidos. Luego usa POST /auth/sistema/{id} para trabajar en él
	@PostMapping
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<SistemaDto> registrar(@AuthenticationPrincipal UsuarioAutenticado u, @RequestBody SistemaDto s) {
		int id = si.crear(u.usuario(), s.aEntidad());
		return ResponseEntity.status(HttpStatus.CREATED).body(SistemaDto.de(si.buscar(id, u.usuario())));
	}

	@PutMapping("/{idsistema}")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> editar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idsistema, @RequestBody SistemaDto s) {
		si.editar(idsistema, u.usuario(), s.aEntidad());
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{idsistema}")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> eliminar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idsistema) {
		si.eliminar(idsistema, u.usuario());
		return ResponseEntity.noContent().build();
	}
}
