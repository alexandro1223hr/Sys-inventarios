package com.sys.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.CamposInterfaz;
import com.sys.interfaces.PermisosInterfaz.Accion;
import com.sys.model.Campos;
import com.sys.security.Acceso;
import com.sys.security.UsuarioAutenticado;

@RestController
public class CamposControlador {

	@Autowired CamposInterfaz ci;
	@Autowired Acceso acceso;

	// Campos para dibujar tablas y formularios del módulo: dueño, o personal con permiso de ver
	@GetMapping("/modulos/{idmodulo}/campos")
	public List<CampoDto> listarVisibles(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo) {
		acceso.exigir(u, idmodulo, Accion.VER);
		return ci.listarVisibles(idmodulo, u.sistema()).stream().map(c -> CampoDto.de(c, idmodulo)).toList();
	}

	// Configuración: incluye los campos ocultos
	@GetMapping("/modulos/{idmodulo}/campos/configuracion")
	@PreAuthorize("hasRole('DUENO')")
	public List<CampoDto> listar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo) {
		return ci.listar(idmodulo, u.sistema()).stream().map(c -> CampoDto.de(c, idmodulo)).toList();
	}

	@PostMapping("/modulos/{idmodulo}/campos")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<CampoDto> crear(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @RequestBody CampoRequest r) {
		Campos c = ci.crear(u.sistema(), idmodulo, r.aEntidad());
		return ResponseEntity.status(HttpStatus.CREATED).body(CampoDto.de(c, idmodulo));
	}

	// El orden de la lista pasa a ser el nuevo orden: debe traer todos los campos del módulo
	@PutMapping("/modulos/{idmodulo}/campos/orden")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> reordenar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @RequestBody OrdenRequest r) {
		ci.reordenar(idmodulo, u.sistema(), r.idcampos());
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/campos/{idcampo}")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> editar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idcampo, @RequestBody CampoRequest r) {
		ci.editar(idcampo, u.sistema(), r.aEntidad());
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/campos/{idcampo}/visibilidad")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> visibilidad(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idcampo, @RequestBody VisibilidadRequest r) {
		if (r.visible() == null) throw new ReglaNegocioException("Falta indicar si el campo es visible");
		ci.cambiarVisibilidad(idcampo, u.sistema(), r.visible());
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/campos/{idcampo}")
	@PreAuthorize("hasRole('DUENO')")
	public ResponseEntity<Void> eliminar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idcampo) {
		ci.eliminar(idcampo, u.sistema());
		return ResponseEntity.noContent().build();
	}
}
