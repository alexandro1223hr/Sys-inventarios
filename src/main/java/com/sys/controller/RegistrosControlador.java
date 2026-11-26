package com.sys.controller;

import static com.sys.dto.Dtos.paginar;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.NoEncontradoException;
import com.sys.interfaces.PermisosInterfaz.Accion;
import com.sys.interfaces.RegistrosInterfaz;
import com.sys.model.Registros;
import com.sys.security.Acceso;
import com.sys.security.UsuarioAutenticado;

// Datos de los módulos personalizados. Cada acción exige el permiso correspondiente en ESE módulo
@RestController
@RequestMapping("/modulos/{idmodulo}/registros")
public class RegistrosControlador {

	@Autowired RegistrosInterfaz ri;
	@Autowired Acceso acceso;

	@GetMapping
	public PaginaDto<RegistroDto> listar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, idmodulo, Accion.VER);
		return PaginaDto.de(ri.listar(u.sistema(), idmodulo, paginar(pagina, tamano)), RegistroDto::de);
	}

	@GetMapping("/filtro/numerico")
	public PaginaDto<RegistroDto> porRangoNumerico(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo,
			@RequestParam int idcampo, @RequestParam BigDecimal min, @RequestParam BigDecimal max,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, idmodulo, Accion.VER);
		return PaginaDto.de(ri.porRangoNumerico(u.sistema(), idmodulo, idcampo, min, max, paginar(pagina, tamano)), RegistroDto::de);
	}

	@GetMapping("/filtro/fecha")
	public PaginaDto<RegistroDto> porRangoFecha(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo,
			@RequestParam int idcampo,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, idmodulo, Accion.VER);
		return PaginaDto.de(ri.porRangoFecha(u.sistema(), idmodulo, idcampo, desde, hasta, paginar(pagina, tamano)), RegistroDto::de);
	}

	@GetMapping("/filtro/texto")
	public PaginaDto<RegistroDto> porTexto(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo,
			@RequestParam int idcampo, @RequestParam String valor,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, idmodulo, Accion.VER);
		return PaginaDto.de(ri.porTexto(u.sistema(), idmodulo, idcampo, valor, paginar(pagina, tamano)), RegistroDto::de);
	}

	@GetMapping("/{idregistro}")
	public RegistroDto buscar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @PathVariable long idregistro) {
		acceso.exigir(u, idmodulo, Accion.VER);
		return RegistroDto.de(delModulo(idregistro, idmodulo, u.sistema()));
	}

	@PostMapping
	public ResponseEntity<RegistroDto> crear(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @RequestBody RegistroRequest r) {
		acceso.exigir(u, idmodulo, Accion.CREAR);
		Registros nuevo = ri.crear(u.sistema(), idmodulo, r.datos());
		return ResponseEntity.status(HttpStatus.CREATED).body(RegistroDto.de(nuevo));
	}

	// Reemplaza todos los valores del registro
	@PutMapping("/{idregistro}")
	public RegistroDto editar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo,
			@PathVariable long idregistro, @RequestBody RegistroRequest r) {
		acceso.exigir(u, idmodulo, Accion.EDITAR);
		delModulo(idregistro, idmodulo, u.sistema());
		return RegistroDto.de(ri.editar(idregistro, u.sistema(), r.datos()));
	}

	@DeleteMapping("/{idregistro}")
	public ResponseEntity<Void> eliminar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idmodulo, @PathVariable long idregistro) {
		acceso.exigir(u, idmodulo, Accion.ELIMINAR);
		delModulo(idregistro, idmodulo, u.sistema());
		ri.eliminar(idregistro, u.sistema());
		return ResponseEntity.noContent().build();
	}

	// El permiso se comprobó para el módulo de la URL: el registro debe pertenecer a ESE módulo.
	// Sin esto, quien tiene permiso en un módulo podría tocar registros de otro con solo cambiar el id.
	private Registros delModulo(long idregistro, int idmodulo, int idsistema) {
		Registros r = ri.buscar(idregistro, idsistema);
		if (r == null || !r.getModulo().getIdmodulo().equals(idmodulo)) throw new NoEncontradoException("El registro no existe");
		return r;
	}
}
