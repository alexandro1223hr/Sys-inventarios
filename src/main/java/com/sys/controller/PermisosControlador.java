package com.sys.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.PermisoDto;
import com.sys.interfaces.PermisosInterfaz;
import com.sys.security.UsuarioAutenticado;

// Qué puede hacer cada empleado en cada módulo. Solo el dueño
@RestController
@RequestMapping("/personal/{idpersonal}/permisos")
@PreAuthorize("hasRole('DUENO')")
public class PermisosControlador {

	@Autowired PermisosInterfaz pi;

	// Solo aparecen los módulos con permisos asignados; los que no aparecen equivalen a "sin acceso"
	@GetMapping
	public List<PermisoDto> listar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idpersonal) {
		return pi.listarPorPersonal(idpersonal, u.sistema()).stream().map(PermisoDto::de).toList();
	}

	// Reemplaza la matriz completa del empleado (lo que se omite queda sin permisos)
	@PutMapping
	public ResponseEntity<Void> guardar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idpersonal,
			@RequestBody List<PermisoDto> permisos) {
		pi.guardarTodos(u.sistema(), idpersonal, permisos.stream().map(PermisoDto::aEntidad).toList());
		return ResponseEntity.noContent().build();
	}
}
