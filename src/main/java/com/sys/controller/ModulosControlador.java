package com.sys.controller;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.ModulosInterfaz;
import com.sys.interfaces.PermisosInterfaz;
import com.sys.model.Modulos;
import com.sys.model.Permisos;
import com.sys.security.UsuarioAutenticado;

@RestController
@RequestMapping("/modulos")
public class ModulosControlador {

	@Autowired ModulosInterfaz mi;
	@Autowired PermisosInterfaz pi;

	// Menú: el dueño ve los módulos visibles; el personal, solo aquellos donde puede ver (y nunca Personal)
	@GetMapping
	public List<ModuloDto> menu(@AuthenticationPrincipal UsuarioAutenticado u) {
		int s = u.sistema();
		List<Modulos> modulos = mi.listarVisibles(s);
		if (u.esDueno()) return modulos.stream().map(ModuloDto::de).toList();

		Set<Integer> permitidos = pi.listarPorPersonal(u.idpersonal(), s).stream()
				.filter(Permisos::isPuedever)
				.map(p -> p.getId().getIdmodulo())
				.collect(Collectors.toSet());
		return modulos.stream()
				.filter(m -> !"personal".equals(m.getPredefinido()) && permitidos.contains(m.getIdmodulo()))
				.map(ModuloDto::de).toList();
	}

	// Pantalla de configuración: incluye los módulos ocultos
	@GetMapping("/configuracion")
	@PreAuthorize("hasRole('DUENO')")
	public List<ModuloDto> configuracion(@AuthenticationPrincipal UsuarioAutenticado u) {
		return mi.listar(u.sistema()).stream().map(ModuloDto::de).toList();
	}

	@PostMapping
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<ModuloDto> crear(@AuthenticationPrincipal UsuarioAutenticado u, @RequestBody ModuloRequest r) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ModuloDto.de(mi.crear(u.sistema(), r.nombremodulo())));
	}

	@PutMapping("/{idmodulo}")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> renombrar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @RequestBody ModuloRequest r) {
		mi.renombrar(idmodulo, u.sistema(), r.nombremodulo());
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/{idmodulo}/visibilidad")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> visibilidad(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @RequestBody VisibilidadRequest r) {
		if (r.visible() == null) throw new ReglaNegocioException("Falta indicar si el módulo es visible");
		mi.cambiarVisibilidad(idmodulo, u.sistema(), r.visible());
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{idmodulo}")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> eliminar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo) {
		mi.eliminar(idmodulo, u.sistema());
		return ResponseEntity.noContent().build();
	}
}
