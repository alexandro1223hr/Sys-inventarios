package com.sys.controller;

import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import static com.sys.dto.Dtos.paginar;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sys.dto.Dtos.*;
import com.sys.exception.NoEncontradoException;
import com.sys.interfaces.PermisosInterfaz.Accion;
import com.sys.interfaces.ProductosInterfaz;
import com.sys.model.Productos;
import com.sys.security.Acceso;
import com.sys.security.UsuarioAutenticado;

@RestController
@RequestMapping("/productos")
public class ProductosControlador {

	private static final String MODULO = "productos";

	@Autowired ProductosInterfaz ps;
	@Autowired Acceso acceso;

	@GetMapping
	public PaginaDto<ProductoDto> listar(@AuthenticationPrincipal UsuarioAutenticado u,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		acceso.exigir(u, MODULO, Accion.VER);
		return PaginaDto.de(ps.listar(u.sistema(), paginar(pagina, tamano)), ProductoDto::de);
	}

	@GetMapping("/stockbajo")
	public List<ProductoDto> stockBajo(@AuthenticationPrincipal UsuarioAutenticado u) {
		acceso.exigir(u, MODULO, Accion.VER);
		return ps.stockBajo(u.sistema()).stream().map(ProductoDto::de).toList();
	}

	@GetMapping("/{idproducto}")
	public ProductoDto buscar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idproducto) {
		acceso.exigir(u, MODULO, Accion.VER);
		Productos p = ps.buscar(idproducto, u.sistema());
		if (p == null) throw new NoEncontradoException("El producto no existe");
		return ProductoDto.de(p);
	}

	// stockinicial (opcional) registra la Entrada inicial; el stock nunca se envía directamente
	@PostMapping
	public ResponseEntity<ProductoDto> registrar(@AuthenticationPrincipal UsuarioAutenticado u, @RequestBody ProductoRequest r) {
		acceso.exigir(u, MODULO, Accion.CREAR);
		boolean conStock = r.stockinicial() != null && r.stockinicial() != 0;
		Productos nuevo = conStock
				? ps.crearConStock(u.sistema(), r.aEntidad(), r.stockinicial(), u.idpersonal())
				: ps.guardar(u.sistema(), r.aEntidad());
		return ResponseEntity.status(HttpStatus.CREATED).body(ProductoDto.de(nuevo));
	}

	// No modifica el stock: para eso están los movimientos
	@PutMapping("/{idproducto}")
	public ProductoDto editar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idproducto, @RequestBody ProductoRequest r) {
		acceso.exigir(u, MODULO, Accion.EDITAR);
		Productos p = r.aEntidad();
		p.setIdproducto(idproducto);
		return ProductoDto.de(ps.guardar(u.sistema(), p));
	}

	@DeleteMapping("/{idproducto}")
	public ResponseEntity<Void> eliminar(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idproducto) {
		acceso.exigir(u, MODULO, Accion.ELIMINAR);
		ps.eliminar(idproducto, u.sistema());
		return ResponseEntity.noContent().build();
	}

	// Sube y guarda en un solo paso (multipart, campo "imagen"). Reemplaza la anterior, que se borra de Cloudinary.
	// Para un producto nuevo: primero POST /productos y luego esta llamada con su id
	@PutMapping(value = "/{idproducto}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ProductoDto subirImagen(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idproducto,
			@RequestParam("imagen") MultipartFile imagen) {
		acceso.exigir(u, MODULO, Accion.EDITAR);
		return conProducto(ps.cambiarImagen(idproducto, u.sistema(), imagen));
	}

	@DeleteMapping("/{idproducto}/imagen")
	public ProductoDto quitarImagen(@AuthenticationPrincipal UsuarioAutenticado u, @PathVariable int idproducto) {
		acceso.exigir(u, MODULO, Accion.EDITAR);
		return conProducto(ps.quitarImagen(idproducto, u.sistema()));
	}

	private ProductoDto conProducto(Productos p) {
		if (p == null) throw new NoEncontradoException("El producto no existe");
		return ProductoDto.de(p);
	}
}
