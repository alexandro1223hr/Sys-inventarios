package com.sys.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.RegistrosInterfaz;
import com.sys.model.Campos;
import com.sys.model.Modulos;
import com.sys.model.Registros;
import com.sys.model.Registrosindice;
import com.sys.repository.CamposRepositorio;
import com.sys.repository.ModulosRepositorio;
import com.sys.repository.RegistrosRepositorio;
import com.sys.repository.RegistrosindiceRepositorio;

@Service
public class RegistrosServicio implements RegistrosInterfaz {

	@Autowired RegistrosRepositorio rr;
	@Autowired RegistrosindiceRepositorio rir;
	@Autowired ModulosRepositorio mr;
	@Autowired CamposRepositorio cr;

	@Override
	@Transactional(readOnly = true)
	public Page<Registros> listar(int idsistema, int idmodulo, Pageable pageable) {
		return rr.listar(idsistema, idmodulo, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Registros> porRangoNumerico(int idsistema, int idmodulo, int idcampo,
			BigDecimal min, BigDecimal max, Pageable pageable) {
		if (min == null || max == null || min.compareTo(max) > 0) throw new ReglaNegocioException("El rango no es válido");
		campoFiltrable(idsistema, idmodulo, idcampo, "numero", "decimal");
		return rr.porRangoNumerico(idsistema, idmodulo, idcampo, min, max, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Registros> porRangoFecha(int idsistema, int idmodulo, int idcampo,
			LocalDateTime desde, LocalDateTime hasta, Pageable pageable) {
		if (desde == null || hasta == null || desde.isAfter(hasta)) throw new ReglaNegocioException("El rango de fechas no es válido");
		campoFiltrable(idsistema, idmodulo, idcampo, "fecha");
		return rr.porRangoFecha(idsistema, idmodulo, idcampo, desde, hasta, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<Registros> porTexto(int idsistema, int idmodulo, int idcampo, String valor, Pageable pageable) {
		if (valor == null || valor.isBlank()) throw new ReglaNegocioException("Falta el texto a buscar");
		campoFiltrable(idsistema, idmodulo, idcampo, "texto");
		return rr.porTexto(idsistema, idmodulo, idcampo, Indexador.clave(valor), pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public Registros buscar(long idregistro, int idsistema) {
		return rr.buscar(idregistro, idsistema).orElse(null);
	}

	@Override
	@Transactional
	public Registros crear(int idsistema, int idmodulo, Map<String, Object> datos) {
		Modulos m = Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
		if (m.getPredefinido() != null) {
			throw new ReglaNegocioException("Este módulo tiene su propia pantalla; los registros dinámicos son para módulos personalizados");
		}
		Map<String, Campos> activos = activos(idmodulo, idsistema);
		Map<String, Object> limpio = validar(datos, activos);

		Registros r = new Registros();
		r.setSistema(m.getSistema());
		r.setModulo(m);
		r.setDatos(limpio);
		r.setEliminado(false);
		r = rr.save(r); // IDENTITY: inserta de inmediato, así ya existe idregistro para el índice

		for (Campos c : activos.values()) {
			Object v = limpio.get(String.valueOf(c.getIdcampo()));
			if (c.isFiltrable() && v != null) r.agregarindice(Indexador.nueva(r, c, v)); // cascade lo persiste
		}
		return r;
	}

	@Override
	@Transactional
	public Registros editar(long idregistro, int idsistema, Map<String, Object> datos) {
		Registros r = Reglas.existe(rr.buscarConIndice(idregistro, idsistema).orElse(null), "El registro");
		Map<String, Campos> activos = activos(r.getModulo().getIdmodulo(), idsistema);
		Map<String, Object> limpio = validar(datos, activos); // reemplaza todos los valores
		r.setDatos(limpio);

		// Sincroniza el índice: actualiza lo existente, agrega lo nuevo y quita lo que ya no aplica
		Map<Integer, Registrosindice> actuales = new HashMap<>();
		for (Registrosindice i : r.getIndice()) actuales.put(i.getId().getIdcampo(), i);

		Set<Integer> vigentes = new HashSet<>();
		for (Campos c : activos.values()) {
			Object v = limpio.get(String.valueOf(c.getIdcampo()));
			if (!c.isFiltrable() || v == null) continue;
			vigentes.add(c.getIdcampo());
			Registrosindice fila = actuales.get(c.getIdcampo());
			if (fila == null) r.agregarindice(Indexador.nueva(r, c, v));
			else Indexador.aplicar(fila, c, v);
		}
		r.getIndice().removeIf(i -> !vigentes.contains(i.getId().getIdcampo())); // orphanRemoval las borra
		return r;
	}

	@Override
	@Transactional
	public void eliminar(long idregistro, int idsistema) {
		Registros r = Reglas.existe(rr.buscar(idregistro, idsistema).orElse(null), "El registro");
		rir.eliminarPorRegistro(idregistro); // el borrado lógico no dispara el ON DELETE CASCADE
		rr.delete(r);                        // borrado lógico (@SQLDelete)
	}

	// Campos vigentes del módulo, por id (como clave del JSON)
	private Map<String, Campos> activos(int idmodulo, int idsistema) {
		Map<String, Campos> mapa = new LinkedHashMap<>();
		for (Campos c : cr.listar(idmodulo, idsistema)) mapa.put(String.valueOf(c.getIdcampo()), c);
		return mapa;
	}

	// Valida cada valor contra el tipo de su campo; los vacíos se omiten
	private Map<String, Object> validar(Map<String, Object> datos, Map<String, Campos> activos) {
		if (datos == null) throw new ReglaNegocioException("Faltan los datos del registro");
		Map<String, Object> limpio = new LinkedHashMap<>();
		for (Map.Entry<String, Object> e : datos.entrySet()) {
			Campos c = activos.get(e.getKey());
			if (c == null) throw new ReglaNegocioException("Campo desconocido: " + e.getKey());
			Object v = Indexador.normalizar(c, e.getValue());
			if (v != null) limpio.put(e.getKey(), v);
		}
		if (limpio.isEmpty()) throw new ReglaNegocioException("El registro no tiene ningún valor");
		return limpio;
	}

	// El campo debe ser del módulo, estar marcado como filtrable y ser de un tipo compatible con el filtro
	private void campoFiltrable(int idsistema, int idmodulo, int idcampo, String... tipos) {
		Campos c = Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo");
		if (c.getModulo().getIdmodulo() != idmodulo) throw new ReglaNegocioException("El campo no pertenece al módulo");
		if (!c.isFiltrable()) throw new ReglaNegocioException("El campo no es filtrable");
		if (!Arrays.asList(tipos).contains(c.getTipocampo())) {
			throw new ReglaNegocioException("El campo no admite este tipo de filtro");
		}
	}
}
