package com.sys.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.ProductosInterfaz;
import com.sys.model.Productos;
import com.sys.repository.ProcedimientosRepositorio;
import com.sys.repository.ProductosRepositorio;
import com.sys.repository.SistemasRepositorio;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class ProductosServicio implements ProductosInterfaz {

	private static final BigDecimal PRECIO_MAX = new BigDecimal("99999999.99"); // numeric(10,2)

	@Autowired ProductosRepositorio pr;
	@Autowired SistemasRepositorio sr;
	@Autowired ProcedimientosRepositorio proc;
	@PersistenceContext EntityManager em;

	@Override
	@Transactional(readOnly = true)
	public Page<Productos> listar(int idsistema, Pageable pageable) {
		return pr.listar(idsistema, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Productos buscar(int idproducto, int idsistema) {
		return pr.buscar(idproducto, idsistema).orElse(null);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Productos> stockBajo(int idsistema) {
		return pr.stockBajo(idsistema);
	}

	@Override
	@Transactional
	public Productos guardar(int idsistema, Productos p) {
		if (p == null) throw new ReglaNegocioException("Faltan los datos del producto");
		if (p.getIdproducto() == null) {
			Productos n = nuevo(idsistema, p);
			em.refresh(n); // trae el stock inicial (0) que puso la BD
			return n;
		}
		Productos actual = Reglas.existe(pr.buscar(p.getIdproducto(), idsistema).orElse(null), "El producto");
		copiar(p, actual); // el stock no se toca: solo cambia con movimientos
		return pr.save(actual);
	}

	@Override
	@Transactional
	public Productos crearConStock(int idsistema, Productos p, int stockinicial, Integer idpersonal) {
		if (p == null) throw new ReglaNegocioException("Faltan los datos del producto");
		if (stockinicial < 0) throw new ReglaNegocioException("El stock inicial no puede ser negativo");

		Productos n = nuevo(idsistema, p); // IDENTITY: la fila ya está insertada, el procedimiento la encuentra
		if (stockinicial > 0) {
			try {
				proc.registrarMovimiento(idsistema, n.getIdproducto(), "Entrada", stockinicial, "Stock inicial", idpersonal);
			} catch (RuntimeException e) {
				throw ReglaNegocioException.traducir(e);
			}
		}
		em.refresh(n); // stock es solo lectura: se vuelve a leer lo que dejó el procedimiento
		return n;
	}

	@Override
	@Transactional
	public void eliminar(int idproducto, int idsistema) {
		Productos p = Reglas.existe(pr.buscar(idproducto, idsistema).orElse(null), "El producto");
		pr.delete(p); // borrado lógico: las ventas y movimientos antiguos conservan su referencia
	}

	private Productos nuevo(int idsistema, Productos origen) {
		Productos n = new Productos();
		n.setSistema(Reglas.existe(sr.findById(idsistema).filter(x -> !x.isEliminado()).orElse(null), "El sistema"));
		copiar(origen, n);
		n.setEliminado(false);
		return pr.save(n);
	}

	// Copia y valida campo por campo: nunca se guarda directamente el objeto que llega del cliente
	private void copiar(Productos o, Productos d) {
		d.setNombreproducto(Reglas.texto(o.getNombreproducto(), "El nombre del producto", 120));

		BigDecimal precio = o.getPrecio();
		if (precio == null || precio.signum() < 0 || precio.compareTo(PRECIO_MAX) > 0) {
			throw new ReglaNegocioException("El precio no es válido");
		}
		d.setPrecio(precio.setScale(2, RoundingMode.HALF_UP));

		int minimo = o.getStockminimo() == null ? 0 : o.getStockminimo();
		if (minimo < 0) throw new ReglaNegocioException("El stock mínimo no puede ser negativo");
		d.setStockminimo(minimo);

		d.setFechavencimiento(o.getFechavencimiento());
		d.setLote(Reglas.opcional(o.getLote(), "El lote", 120));
		d.setCodigoqr(Reglas.opcional(o.getCodigoqr(), "El código QR", 255)); // vacío -> null (índice único parcial)
		d.setImagenurl(Reglas.opcional(o.getImagenurl(), "La imagen", 255));
	}
}
