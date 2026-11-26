package com.sys.controller;

import static com.sys.dto.Dtos.paginar;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.NoEncontradoException;
import com.sys.interfaces.DetalleventasInterfaz;
import com.sys.interfaces.PermisosInterfaz.Accion;
import com.sys.interfaces.VentasInterfaz;
import com.sys.model.Ventas;
import com.sys.repository.ProcedimientosRepositorio.ItemVenta;
import com.sys.repository.ProcedimientosRepositorio.ResultadoVenta;
import com.sys.security.Acceso;
import com.sys.security.UsuarioAutenticado;

@RestController
@RequestMapping("/ventas")
public class VentasControlador {

	private static final String MODULO = "ventas";

	@Autowired VentasInterfaz vi;
	@Autowired DetalleventasInterfaz di;
	@Autowired Acceso acceso;

	// Sin fechas: ventas de hoy. Solo desde: ese día. (La fecha de "hoy" usa la zona horaria del servidor)
	@GetMapping
	public PaginaDto<VentaDto> listar(@AuthenticationPrincipal UsuarioAutenticado u,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, MODULO, Accion.VER);
		LocalDate d = desde != null ? desde : LocalDate.now();
		LocalDate h = hasta != null ? hasta : d;
		return PaginaDto.de(vi.listar(u.sistema(), d, h, paginar(pagina, tamano)), VentaDto::de);
	}

	// La venta con sus líneas
	@GetMapping("/{idventa}")
	public VentaDto buscar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable long idventa) {
		acceso.exigir(u, MODULO, Accion.VER);
		Ventas v = vi.buscar(idventa, u.sistema());
		if (v == null) throw new NoEncontradoException("La venta no existe");
		List<DetalleVentaDto> detalles = di.listar(idventa, u.sistema()).stream().map(DetalleVentaDto::de).toList();
		return VentaDto.de(v, detalles);
	}

	// El cliente envía solo qué y cuánto: el precio y el total los calcula la base de datos
	@PostMapping
	public ResponseEntity<ResultadoVenta> registrar(@AuthenticationPrincipal UsuarioAutenticado u, @RequestBody VentaRequest r) {
		acceso.exigir(u, MODULO, Accion.CREAR);
		List<ItemVenta> items = r.items() == null ? List.of()
				: r.items().stream().map(i -> new ItemVenta(i.idproducto(), i.cantidad())).toList();
		ResultadoVenta rv = vi.registrar(u.sistema(), u.idpersonal(), r.cliente(), items); // idpersonal null = administrador
		return ResponseEntity.status(HttpStatus.CREATED).body(rv);
	}
}
