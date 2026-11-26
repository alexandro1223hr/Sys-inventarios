package com.sys.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.ModulosInterfaz;
import com.sys.model.Modulos;
import com.sys.model.Sistemas;
import com.sys.repository.ModulosRepositorio;
import com.sys.repository.PersonalRepositorio;
import com.sys.repository.SistemasRepositorio;

@Service
public class ModulosServicio implements ModulosInterfaz {

	@Autowired ModulosRepositorio mr;
	@Autowired SistemasRepositorio sr;
	@Autowired PersonalRepositorio per;

	@Override
	@Transactional(readOnly = true)
	public List<Modulos> listar(int idsistema) {
		return mr.listar(idsistema);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Modulos> listarVisibles(int idsistema) {
		return mr.listarVisibles(idsistema);
	}

	@Override
	@Transactional(readOnly = true)
	public Modulos buscar(int idmodulo, int idsistema) {
		return mr.buscar(idmodulo, idsistema).orElse(null);
	}

	@Override
	@Transactional
	public Modulos crear(int idsistema, String nombremodulo) {
		Sistemas s = Reglas.existe(sr.findById(idsistema).filter(x -> !x.isEliminado()).orElse(null), "El sistema");
		String nombre = Reglas.texto(nombremodulo, "El nombre del módulo", 50);
		nombreLibre(idsistema, nombre, null);

		Modulos m = new Modulos();
		m.setSistema(s);
		m.setNombremodulo(nombre);
		m.setPredefinido(null);   // los creados por el usuario siempre son personalizados
		m.setOcultable(false);
		m.setVisible(true);
		m.setEliminado(false);
		return mr.save(m);
	}

	@Override
	@Transactional
	public void renombrar(int idmodulo, int idsistema, String nombremodulo) {
		Modulos m = Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
		String nombre = Reglas.texto(nombremodulo, "El nombre del módulo", 50);
		nombreLibre(idsistema, nombre, m.getIdmodulo());
		m.setNombremodulo(nombre);
		mr.save(m);
	}

	@Override
	@Transactional
	public void cambiarVisibilidad(int idmodulo, int idsistema, boolean visible) {
		Modulos m = Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
		if (!visible) {
			if (!m.isOcultable()) throw new ReglaNegocioException("Este módulo no se puede ocultar");
			if ("personal".equals(m.getPredefinido()) && !per.listar(idsistema).isEmpty()) {
				throw new ReglaNegocioException("Elimina primero a tu personal para poder ocultar este módulo");
			}
		}
		m.setVisible(visible);
		mr.save(m);
	}

	@Override
	@Transactional
	public void eliminar(int idmodulo, int idsistema) {
		Modulos m = Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
		if (m.getPredefinido() != null) {
			throw new ReglaNegocioException("Los módulos predefinidos no se eliminan; puedes ocultarlos si no los necesitas");
		}
		mr.delete(m); // borrado lógico: sus campos y registros se conservan
	}

	private void nombreLibre(int idsistema, String nombre, Integer idExcluir) {
		for (Modulos x : mr.listar(idsistema)) {
			if (!x.getIdmodulo().equals(idExcluir) && x.getNombremodulo().equalsIgnoreCase(nombre)) {
				throw new ReglaNegocioException("Ya existe un módulo con ese nombre");
			}
		}
	}
}
