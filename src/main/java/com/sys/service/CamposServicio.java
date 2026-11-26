package com.sys.service;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.CamposInterfaz;
import com.sys.interfaces.RegistrosindiceInterfaz;
import com.sys.model.Campos;
import com.sys.model.Modulos;
import com.sys.repository.CamposRepositorio;
import com.sys.repository.ModulosRepositorio;
import com.sys.repository.RegistrosRepositorio;

@Service
public class CamposServicio implements CamposInterfaz {

	private static final Set<String> TIPOS = Set.of("texto", "numero", "decimal", "fecha", "imagen");
	private static final Set<String> INDEXABLES = Set.of("texto", "numero", "decimal", "fecha");

	@Autowired CamposRepositorio cr;
	@Autowired ModulosRepositorio mr;
	@Autowired RegistrosRepositorio rr;
	@Autowired RegistrosindiceInterfaz ri;

	@Override
	@Transactional(readOnly = true)
	public List<Campos> listar(int idmodulo, int idsistema) {
		return cr.listar(idmodulo, idsistema);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Campos> listarVisibles(int idmodulo, int idsistema) {
		return cr.listarVisibles(idmodulo, idsistema);
	}

	@Override
	@Transactional(readOnly = true)
	public Campos buscar(int idcampo, int idsistema) {
		return cr.buscar(idcampo, idsistema).orElse(null);
	}

	@Override
	@Transactional
	public Campos crear(int idsistema, int idmodulo, Campos c) {
		if (c == null) throw new ReglaNegocioException("Faltan los datos del campo");
		Modulos m = Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
		if (m.getPredefinido() != null) {
			throw new ReglaNegocioException("Solo se pueden agregar campos a módulos personalizados");
		}

		String nombre = Reglas.texto(c.getNombrecampo(), "El nombre del campo", 50);
		String tipo = tipoValido(c.getTipocampo());
		if (c.isFiltrable() && !INDEXABLES.contains(tipo)) {
			throw new ReglaNegocioException("Un campo de tipo " + tipo + " no puede ser filtrable");
		}

		List<Campos> existentes = cr.listar(idmodulo, idsistema);
		nombreLibre(existentes, nombre, null);
		int orden = existentes.stream().mapToInt(x -> x.getOrden() == null ? 0 : x.getOrden()).max().orElse(0) + 1;

		Campos n = new Campos();
		n.setModulo(m);
		n.setNombrecampo(nombre);
		n.setTipocampo(tipo);
		n.setColumna(null);          // personalizado: su valor vive en Registros.datos
		n.setOcultable(false);
		n.setVisible(true);
		n.setFiltrable(c.isFiltrable()); // sin backfill: aún no hay valores para este campo
		n.setOrden(orden);
		n.setEliminado(false);
		return cr.save(n);
	}

	@Override
	@Transactional
	public void editar(int idcampo, int idsistema, Campos cambios) {
		if (cambios == null) throw new ReglaNegocioException("Faltan los datos del campo");
		Campos c = Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo");
		int idmodulo = c.getModulo().getIdmodulo();

		String nombre = Reglas.texto(cambios.getNombrecampo(), "El nombre del campo", 50);
		nombreLibre(cr.listar(idmodulo, idsistema), nombre, c.getIdcampo());
		c.setNombrecampo(nombre);

		if (c.getColumna() != null) { // campo de sistema: solo se renombra
			cr.save(c);
			return;
		}

		String tipo = tipoValido(cambios.getTipocampo());
		if (!tipo.equals(c.getTipocampo())) {
			if (!rr.lote(idmodulo, 0L, PageRequest.of(0, 1)).isEmpty()) {
				throw new ReglaNegocioException("No se puede cambiar el tipo: el módulo ya tiene registros");
			}
			c.setTipocampo(tipo);
		}

		boolean antes = c.isFiltrable();
		boolean ahora = cambios.isFiltrable();
		if (ahora && !INDEXABLES.contains(c.getTipocampo())) {
			throw new ReglaNegocioException("Un campo de tipo " + c.getTipocampo() + " no puede ser filtrable");
		}
		c.setFiltrable(ahora);
		cr.save(c);

		// Siempre al final: el backfill hace flush y clear del contexto de persistencia
		if (!antes && ahora) ri.indexarCampo(idcampo, idsistema);
		else if (antes && !ahora) ri.quitarCampo(idcampo, idsistema);
	}

	@Override
	@Transactional
	public void cambiarVisibilidad(int idcampo, int idsistema, boolean visible) {
		Campos c = Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo");
		if (!visible && !c.isOcultable()) throw new ReglaNegocioException("Este campo no se puede ocultar");
		c.setVisible(visible);
		cr.save(c);
	}

	@Override
	@Transactional
	public void reordenar(int idmodulo, int idsistema, List<Integer> idcampos) {
		Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
		if (idcampos == null) throw new ReglaNegocioException("Falta la lista de campos");

		List<Campos> campos = cr.listar(idmodulo, idsistema);
		Map<Integer, Campos> porId = new HashMap<>();
		for (Campos x : campos) porId.put(x.getIdcampo(), x);

		Set<Integer> pedidos = new HashSet<>(idcampos);
		if (pedidos.size() != idcampos.size() || !pedidos.equals(porId.keySet())) {
			throw new ReglaNegocioException("La lista debe contener exactamente los campos del módulo, sin repetir");
		}

		int orden = 1;
		for (Integer id : idcampos) porId.get(id).setOrden(orden++);
		cr.saveAll(campos);
	}

	@Override
	@Transactional
	public void eliminar(int idcampo, int idsistema) {
		Campos c = Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo");
		if (c.getColumna() != null) {
			throw new ReglaNegocioException("Los campos de sistema no se eliminan; puedes ocultarlos si no los necesitas");
		}
		ri.quitarCampo(idcampo, idsistema); // antes de eliminar: quitarCampo solo ve campos activos
		cr.delete(c);                       // borrado lógico: los valores quedan en el JSON de los registros
	}

	private String tipoValido(String tipo) {
		String t = tipo == null ? "" : tipo.trim().toLowerCase(Locale.ROOT);
		if (!TIPOS.contains(t)) {
			throw new ReglaNegocioException("El tipo debe ser: texto, numero, decimal, fecha o imagen");
		}
		return t;
	}

	private void nombreLibre(List<Campos> campos, String nombre, Integer idExcluir) {
		for (Campos x : campos) {
			if (!x.getIdcampo().equals(idExcluir) && x.getNombrecampo().equalsIgnoreCase(nombre)) {
				throw new ReglaNegocioException("Ya existe un campo con ese nombre en el módulo");
			}
		}
	}
}
