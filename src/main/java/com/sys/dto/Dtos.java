package com.sys.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.sys.cloudinary.CloudinaryUrl;
import com.sys.model.Campos;
import com.sys.model.Detalleventas;
import com.sys.model.Modulos;
import com.sys.model.Movimientosinventario;
import com.sys.model.Permisos;
import com.sys.model.Permisosid;
import com.sys.model.Personal;
import com.sys.model.Productos;
import com.sys.model.Registros;
import com.sys.model.Sistemas;
import com.sys.model.Ventas;

/**
 * Objetos de entrada/salida de la API. Los controladores nunca devuelven entidades:
 * con open-in-view=false las relaciones lazy fallarían y las bidireccionales causarían recursión.
 * Nombres en minúsculas: son también los nombres de las propiedades del JSON.
 */
public final class Dtos {

	private Dtos() {}

	// ---------- Paginación ----------
	/** Tamaño entre 1 y 100 (20 por defecto). Sin Sort: el orden ya viene en cada consulta. */
	public static Pageable paginar(Integer pagina, Integer tamano) {
		int p = pagina == null ? 0 : Math.max(0, pagina);
		int t = tamano == null ? 20 : Math.min(100, Math.max(1, tamano));
		return PageRequest.of(p, t);
	}

	public record PaginaDto<T>(List<T> contenido, int pagina, int tamano, long total, int paginas) {
		public static <E, R> PaginaDto<R> de(Page<E> p, Function<E, R> f) {
			return new PaginaDto<>(p.getContent().stream().map(f).toList(),
					p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
		}
	}

	// ---------- Autenticación ----------
	public record GoogleRequest(String credencial) {}
	public record LoginRequest(String correo, String contrasena) {}
	public record CuentaRequest(String correo, String contrasena) {}
	public record TokenResponse(String token, String tipo, SistemaDto sistema) {}
	public record YoDto(String correo, String tipo, Integer idusuario, Integer idpersonal,
			Integer idsistema, List<PermisoDto> permisos) {}

	// ---------- Sistemas ----------
	// logourl solo se devuelve: se cambia con PUT /sistemas/{id}/logo (lo que llegue aquí se ignora)
	public record SistemaDto(Integer idsistema, String nombrenegocio, String colorprincipal,
			String colorsecundario, String logourl) {
		public static SistemaDto de(Sistemas s) {
			return new SistemaDto(s.getIdsistema(), s.getNombrenegocio(), s.getColorprincipal(),
					s.getColorsecundario(), s.getLogourl());
		}
		public Sistemas aEntidad() {
			Sistemas s = new Sistemas();
			s.setNombrenegocio(nombrenegocio);
			s.setColorprincipal(colorprincipal);
			s.setColorsecundario(colorsecundario);
			s.setLogourl(logourl);
			return s;
		}
	}

	// ---------- Personal y permisos ----------
	public record PersonalDto(Integer idpersonal, String nombre, String dni, String correo) {
		public static PersonalDto de(Personal p) {
			return new PersonalDto(p.getIdpersonal(), p.getNombre(), p.getDni(), p.getCorreo());
		}
	}

	public record PersonalRequest(String nombre, String dni, String correo, String contrasena) {
		public Personal aEntidad() {
			Personal p = new Personal();
			p.setNombre(nombre);
			p.setDni(dni);
			p.setCorreo(correo);
			p.setContrasena(contrasena);
			return p;
		}
	}

	public record ContrasenaRequest(String contrasena) {}

	public record PermisoDto(Integer idmodulo, String nombremodulo, String predefinido,
			Boolean puedever, Boolean puedecrear, Boolean puedeeditar, Boolean puedeeliminar) {
		public static PermisoDto de(Permisos p) {
			Modulos m = p.getModulo(); // viene cargado (JOIN FETCH)
			return new PermisoDto(p.getId().getIdmodulo(), m.getNombremodulo(), m.getPredefinido(),
					p.isPuedever(), p.isPuedecrear(), p.isPuedeeditar(), p.isPuedeeliminar());
		}
		// Lo que no se envía cuenta como "no"
		public Permisos aEntidad() {
			Permisos p = new Permisos();
			p.setId(new Permisosid(null, idmodulo));
			p.setPuedever(Boolean.TRUE.equals(puedever));
			p.setPuedecrear(Boolean.TRUE.equals(puedecrear));
			p.setPuedeeditar(Boolean.TRUE.equals(puedeeditar));
			p.setPuedeeliminar(Boolean.TRUE.equals(puedeeliminar));
			return p;
		}
	}

	// ---------- Módulos y campos ----------
	public record ModuloDto(Integer idmodulo, String nombremodulo, String predefinido, boolean ocultable, boolean visible) {
		public static ModuloDto de(Modulos m) {
			return new ModuloDto(m.getIdmodulo(), m.getNombremodulo(), m.getPredefinido(), m.isOcultable(), m.isVisible());
		}
	}

	public record ModuloRequest(String nombremodulo) {}
	public record VisibilidadRequest(Boolean visible) {}

	public record CampoDto(Integer idcampo, Integer idmodulo, String nombrecampo, String tipocampo, String columna,
			boolean ocultable, boolean visible, boolean filtrable, Integer orden) {
		public static CampoDto de(Campos c, int idmodulo) {
			return new CampoDto(c.getIdcampo(), idmodulo, c.getNombrecampo(), c.getTipocampo(), c.getColumna(),
					c.isOcultable(), c.isVisible(), c.isFiltrable(), c.getOrden());
		}
	}

	public record CampoRequest(String nombrecampo, String tipocampo, Boolean filtrable) {
		public Campos aEntidad() {
			Campos c = new Campos();
			c.setNombrecampo(nombrecampo);
			c.setTipocampo(tipocampo);
			c.setFiltrable(Boolean.TRUE.equals(filtrable));
			return c;
		}
	}

	public record OrdenRequest(List<Integer> idcampos) {}

	// ---------- Registros de módulos personalizados ----------
	public record RegistroDto(Long idregistro, Integer idmodulo, Map<String, Object> datos,
			Instant fechacreacion, Instant fechaactualizacion) {
		public static RegistroDto de(Registros r) {
			return new RegistroDto(r.getIdregistro(), r.getModulo().getIdmodulo(), r.getDatos(),
					r.getFechacreacion(), r.getFechaactualizacion());
		}
	}

	public record RegistroRequest(Map<String, Object> datos) {}

	// ---------- Productos ----------
	public record ProductoDto(Integer idproducto, String nombreproducto, BigDecimal precio, Integer stock,
			Integer stockminimo, LocalDate fechavencimiento, String lote, String codigoqr, String imagenurl, String miniatura) {
		public static ProductoDto de(Productos p) {
			return new ProductoDto(p.getIdproducto(), p.getNombreproducto(), p.getPrecio(), p.getStock(),
					p.getStockminimo(), p.getFechavencimiento(), p.getLote(), p.getCodigoqr(), p.getImagenurl(),
					CloudinaryUrl.variante(p.getImagenurl(), "c_limit,w_400,f_auto,q_auto"));
		}
	}

	// stockinicial solo se usa al crear: registra la Entrada inicial
	public record ProductoRequest(String nombreproducto, BigDecimal precio, Integer stockminimo,
			LocalDate fechavencimiento, String lote, String codigoqr, Integer stockinicial) {
		public Productos aEntidad() {
			Productos p = new Productos();
			p.setNombreproducto(nombreproducto);
			p.setPrecio(precio);
			p.setStockminimo(stockminimo);
			p.setFechavencimiento(fechavencimiento);
			p.setLote(lote);
			p.setCodigoqr(codigoqr);
			return p;
		}
	}

	// ---------- Ventas ----------
	public record DetalleVentaDto(Long iddetalle, Integer idproducto, String producto, Integer cantidad,
			BigDecimal preciounitario, BigDecimal subtotal) {
		public static DetalleVentaDto de(Detalleventas d) {
			return new DetalleVentaDto(d.getIddetalle(), d.getProducto().getIdproducto(), d.getProducto().getNombreproducto(),
					d.getCantidad(), d.getPreciounitario(),
					d.getPreciounitario().multiply(BigDecimal.valueOf(d.getCantidad())));
		}
	}

	public record VentaDto(Long idventa, Integer idpersonal, String personal, String cliente, BigDecimal total,
			LocalDate fecha, LocalTime hora, List<DetalleVentaDto> detalles) {
		public static VentaDto de(Ventas v) {
			return de(v, null);
		}
		public static VentaDto de(Ventas v, List<DetalleVentaDto> detalles) {
			Personal p = v.getPersonal(); // null = venta del administrador
			return new VentaDto(v.getIdventa(), p == null ? null : p.getIdpersonal(), p == null ? null : p.getNombre(),
					v.getCliente(), v.getTotal(), v.getFecha(), v.getHora(), detalles);
		}
	}

	public record ItemVentaRequest(Integer idproducto, Integer cantidad) {}
	public record VentaRequest(String cliente, List<ItemVentaRequest> items) {}

	// ---------- Movimientos de inventario ----------
	public record MovimientoDto(Long idmovimiento, Integer idproducto, String producto, Integer idpersonal,
			String personal, String tipo, Integer cantidad, LocalDate fecha, LocalTime hora, String motivo) {

		/** Listado general: el producto y el personal vienen cargados (JOIN FETCH). */
		public static MovimientoDto de(Movimientosinventario m) {
			return crear(m, m.getProducto().getIdproducto(), m.getProducto().getNombreproducto());
		}

		/** Kardex: el producto ya se conoce por la URL y no está cargado. */
		public static MovimientoDto deKardex(Movimientosinventario m, int idproducto) {
			return crear(m, idproducto, null);
		}

		private static MovimientoDto crear(Movimientosinventario m, Integer idproducto, String producto) {
			Personal p = m.getPersonal(); // null = administrador
			return new MovimientoDto(m.getIdmovimiento(), idproducto, producto,
					p == null ? null : p.getIdpersonal(), p == null ? null : p.getNombre(),
					m.getTipo(), m.getCantidad(), m.getFecha(), m.getHora(), m.getMotivo());
		}
	}

	public record MovimientoRequest(Integer idproducto, String tipo, Integer cantidad, String motivo) {}
}
