package com.sys.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.PersonalInterfaz;
import com.sys.model.Modulos;
import com.sys.model.Personal;
import com.sys.model.Sistemas;
import com.sys.repository.ModulosRepositorio;
import com.sys.repository.PermisosRepositorio;
import com.sys.repository.PersonalRepositorio;
import com.sys.repository.SistemasRepositorio;
import com.sys.repository.UsuariosRepositorio;

@Service
public class PersonalServicio implements PersonalInterfaz {

	@Autowired PersonalRepositorio pr;
	@Autowired SistemasRepositorio sr;
	@Autowired ModulosRepositorio mr;
	@Autowired PermisosRepositorio permr;
	@Autowired UsuariosRepositorio ur;
	@Autowired PasswordEncoder pe;

	@Override
	@Transactional(readOnly = true)
	public Personal buscarPorCorreo(String correo) {
		if (correo == null || correo.isBlank()) return null;
		return pr.findByCorreo(correo.trim()).orElse(null);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Personal> listar(int idsistema) {
		return pr.listar(idsistema);
	}

	@Override
	@Transactional(readOnly = true)
	public Personal buscar(int idpersonal, int idsistema) {
		return pr.buscar(idpersonal, idsistema).orElse(null);
	}

	@Override
	@Transactional
	public Personal registrar(int idsistema, Personal p) {
		if (p == null) throw new ReglaNegocioException("Faltan los datos del empleado");
		Sistemas s = Reglas.existe(sr.findById(idsistema).filter(x -> !x.isEliminado()).orElse(null), "El sistema");

		Modulos m = mr.buscarPredefinido(idsistema, "personal").orElse(null);
		if (m != null && !m.isVisible()) {
			throw new ReglaNegocioException("El módulo Personal está oculto. Muéstralo para registrar empleados");
		}

		String correo = Reglas.correo(p.getCorreo());
		correoLibre(correo);

		Personal n = new Personal(); // se copian campos uno a uno: nunca se guarda el objeto recibido
		n.setSistema(s);
		n.setNombre(Reglas.texto(p.getNombre(), "El nombre", 200));
		n.setDni(Reglas.opcional(p.getDni(), "El DNI", 20));
		n.setCorreo(correo);
		if (p.getContrasena() != null) n.setContrasena(pe.encode(Reglas.contrasena(p.getContrasena()))); // null = Google
		n.setEliminado(false);
		return pr.save(n);
	}

	@Override
	@Transactional
	public void editar(int idpersonal, int idsistema, Personal cambios) {
		if (cambios == null) throw new ReglaNegocioException("Faltan los datos del empleado");
		Personal p = Reglas.existe(pr.buscar(idpersonal, idsistema).orElse(null), "El empleado");

		String correo = Reglas.correo(cambios.getCorreo());
		if (!correo.equalsIgnoreCase(p.getCorreo())) correoLibre(correo);

		p.setNombre(Reglas.texto(cambios.getNombre(), "El nombre", 200));
		p.setDni(Reglas.opcional(cambios.getDni(), "El DNI", 20));
		p.setCorreo(correo);
		pr.save(p);
	}

	@Override
	@Transactional
	public void cambiarContrasena(int idpersonal, int idsistema, String nueva) {
		Personal p = Reglas.existe(pr.buscar(idpersonal, idsistema).orElse(null), "El empleado");
		p.setContrasena(pe.encode(Reglas.contrasena(nueva)));
		pr.save(p);
	}

	@Override
	@Transactional
	public void eliminar(int idpersonal, int idsistema) {
		Personal p = Reglas.existe(pr.buscar(idpersonal, idsistema).orElse(null), "El empleado");
		permr.eliminarPorPersonal(idpersonal); // Permisos no tiene borrado lógico
		pr.delete(p);                          // borrado lógico: libera el correo (índice único parcial)
	}

	// El correo debe ser único entre empleados activos y también distinto al de cualquier dueño
	private void correoLibre(String correo) {
		if (pr.findByCorreo(correo).isPresent() || ur.findByCorreo(correo).isPresent()) {
			throw new ReglaNegocioException("El correo ya está registrado");
		}
	}
}
