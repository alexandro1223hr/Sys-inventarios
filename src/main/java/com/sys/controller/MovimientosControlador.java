package com.sys.controller;

import static com.sys.dto.Dtos.paginar;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.MovimientosinventarioInterfaz;
import com.sys.interfaces.PermisosInterfaz.Accion;
import com.sys.security.Acceso;
import com.sys.security.UsuarioAutenticado;

@RestController
@RequestMapping("/movimientos")
public class MovimientosControlador {

	private static final String MODULO = "movimientos";

	@Autowired MovimientosinventarioInterfaz mi;
	@Autowired Acceso acceso;

	// Sin fechas: movimientos de hoy
	@GetMapping
	public PaginaDto<MovimientoDto> listar(@AuthenticationPrincipal UsuarioAutenticado u,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, MODULO, Accion.VER);
		LocalDate d = desde != null ? desde : LocalDate.now();
		LocalDate h = hasta != null ? hasta : d;
		return PaginaDto.de(mi.listar(u.sistema(), d, h, paginar(pagina, tamano)), MovimientoDto::de);
	}

	// Kardex de un producto
	@GetMapping("/producto/{idproducto}")
	public PaginaDto<MovimientoDto> porProducto(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idproducto,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, MODULO, Accion.VER);
		return PaginaDto.de(mi.porProducto(idproducto, u.sistema(), paginar(pagina, tamano)), m -> MovimientoDto.deKardex(m, idproducto));
	}

	// tipo: Entrada | Salida | Ajuste. En Ajuste, cantidad es el stock resultante
	@PostMapping
	public ResponseEntity<Void> registrar(@AuthenticationPrincipal UsuarioAutenticado u, @RequestBody MovimientoRequest r) {
		acceso.exigir(u, MODULO, Accion.CREAR);
		if (r.idproducto() == null || r.cantidad() == null) throw new ReglaNegocioException("Faltan el producto y la cantidad");
		mi.registrar(u.sistema(), r.idproducto(), r.tipo(), r.cantidad(), r.motivo(), u.idpersonal());
		return ResponseEntity.status(201).build();
	}
}
