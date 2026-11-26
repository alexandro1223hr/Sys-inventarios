package com.sys.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.PermisosInterfaz;
import com.sys.model.Modulos;
import com.sys.model.Permisos;
import com.sys.model.Permisosid;
import com.sys.model.Personal;
import com.sys.repository.ModulosRepositorio;
import com.sys.repository.PermisosRepositorio;
import com.sys.repository.PersonalRepositorio;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class PermisosServicio implements PermisosInterfaz {

	@Autowired PermisosRepositorio permr;
	@Autowired PersonalRepositorio per;
	@Autowired ModulosRepositorio mr;
	@PersistenceContext EntityManager em;

	@Override
	@Transactional(readOnly = true)
	public List<Permisos> listarPorPersonal(int idpersonal, int idsistema) {
		empleado(idpersonal, idsistema); // el repositorio filtra solo por idpersonal: se valida el sistema aquí
		return permr.listarPorPersonal(idpersonal);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Permisos> listarPorModulo(int idmodulo, int idsistema) {
		modulo(idmodulo, idsistema);
		return permr.listarPorModulo(idmodulo);
	}

	@Override
	@Transactional(readOnly = true)
	public Permisos buscar(int idpersonal, int idmodulo, int idsistema) {
		if (per.buscar(idpersonal, idsistema).isEmpty() || mr.buscar(idmodulo, idsistema).isEmpty()) return null;
		return permr.buscar(idpersonal, idmodulo).orElse(null);
	}

	@Override
	@Transactional
	public void guardar(int idsistema, Permisos p) {
		if (p == null || p.getId() == null || p.getId().getIdpersonal() == null || p.getId().getIdmodulo() == null) {
			throw new ReglaNegocioException("Faltan el empleado y el módulo del permiso");
		}
		Personal pe = empleado(p.getId().getIdpersonal(), idsistema);
		Modulos mo = modulo(p.getId().getIdmodulo(), idsistema);
		upsert(pe, mo, p);
	}

	@Override
	@Transactional
	public void guardarTodos(int idsistema, int idpersonal, List<Permisos> permisos) {
		if (permisos == null) throw new ReglaNegocioException("Falta la lista de permisos");
		Personal pe = empleado(idpersonal, idsistema);

		// Se valida todo antes de tocar la base: si algo falla no se pierde la matriz anterior
		Set<Integer> vistos = new HashSet<>();
		for (Permisos p : permisos) {
			if (p == null || p.getId() == null || p.getId().getIdmodulo() == null) {
				throw new ReglaNegocioException("Cada permiso necesita su módulo");
			}
			if (!vistos.add(p.getId().getIdmodulo())) {
				throw new ReglaNegocioException("Hay un módulo repetido en la lista de permisos");
			}
			modulo(p.getId().getIdmodulo(), idsistema);
			validar(p);
		}

		permr.eliminarPorPersonal(idpersonal);
		for (Permisos p : permisos) {
			upsert(pe, modulo(p.getId().getIdmodulo(), idsistema), p);
		}
	}

	@Override
	@Transactional
	public void eliminar(int idpersonal, int idmodulo, int idsistema) {
		empleado(idpersonal, idsistema);
		modulo(idmodulo, idsistema);
		permr.findById(new Permisosid(idpersonal, idmodulo)).ifPresent(permr::delete); // borrado físico
	}

	@Override
	@Transactional(readOnly = true)
	public boolean tienePermiso(int idpersonal, int idmodulo, int idsistema, Accion accion) {
		Permisos p = buscar(idpersonal, idmodulo, idsistema); // null si el empleado o el módulo no son del sistema
		if (p == null || accion == null) return false;
		return switch (accion) {
			case VER -> p.isPuedever();
			case CREAR -> p.isPuedecrear();
			case EDITAR -> p.isPuedeeditar();
			case ELIMINAR -> p.isPuedeeliminar();
		};
	}

	private Personal empleado(int idpersonal, int idsistema) {
		return Reglas.existe(per.buscar(idpersonal, idsistema).orElse(null), "El empleado");
	}

	private Modulos modulo(int idmodulo, int idsistema) {
		return Reglas.existe(mr.buscar(idmodulo, idsistema).orElse(null), "El módulo");
	}

	private void validar(Permisos p) {
		if (!p.isPuedever() && (p.isPuedecrear() || p.isPuedeeditar() || p.isPuedeeliminar())) {
			throw new ReglaNegocioException("Para crear, editar o eliminar también se debe poder ver");
		}
	}

	// Persiste con clave compuesta explícita (persist directo, sin pasar por merge)
	private void upsert(Personal pe, Modulos mo, Permisos origen) {
		validar(origen);
		Permisosid id = new Permisosid(pe.getIdpersonal(), mo.getIdmodulo());
		Permisos destino = permr.findById(id).orElse(null);
		boolean nuevo = destino == null;
		if (nuevo) {
			destino = new Permisos();
			destino.setId(id);
			destino.setPersonal(pe);
			destino.setModulo(mo);
			destino.setSistema(pe.getSistema());
		}
		destino.setPuedever(origen.isPuedever());
		destino.setPuedecrear(origen.isPuedecrear());
		destino.setPuedeeditar(origen.isPuedeeditar());
		destino.setPuedeeliminar(origen.isPuedeeliminar());
		if (nuevo) em.persist(destino);
	}
}
