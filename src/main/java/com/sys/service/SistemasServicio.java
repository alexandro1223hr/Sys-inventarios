package com.sys.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.SistemasInterfaz;
import com.sys.model.Sistemas;
import com.sys.repository.ProcedimientosRepositorio;
import com.sys.repository.SistemasRepositorio;

@Service
public class SistemasServicio implements SistemasInterfaz {

	@Autowired SistemasRepositorio sr;
	@Autowired ProcedimientosRepositorio proc;

	@Override
	@Transactional(readOnly = true)
	public List<Sistemas> listar(int idusuario) {
		return sr.listar(idusuario);
	}

	@Override
	@Transactional(readOnly = true)
	public Sistemas buscarActual(int idsistema) {
		return sr.findById(idsistema).filter(s -> !s.isEliminado()).orElse(null);
	}

	@Override
	@Transactional(readOnly = true)
	public Sistemas buscar(int idsistema, int idusuario) {
		return sr.buscar(idsistema, idusuario).orElse(null);
	}

	@Override
	@Transactional
	public int crear(int idusuario, Sistemas s) {
		if (s == null) throw new ReglaNegocioException("Faltan los datos del sistema");
		return proc.crearSistema(idusuario,
				Reglas.texto(s.getNombrenegocio(), "El nombre del negocio", 255),
				Reglas.texto(s.getColorprincipal(), "El color principal", 50),
				Reglas.texto(s.getColorsecundario(), "El color secundario", 50),
				Reglas.opcional(s.getLogourl(), "El logo", 255));
	}

	@Override
	@Transactional
	public void editar(int idsistema, int idusuario, Sistemas cambios) {
		if (cambios == null) throw new ReglaNegocioException("Faltan los datos del sistema");
		Sistemas s = Reglas.existe(sr.buscar(idsistema, idusuario).orElse(null), "El sistema");
		s.setNombrenegocio(Reglas.texto(cambios.getNombrenegocio(), "El nombre del negocio", 255));
		s.setColorprincipal(Reglas.texto(cambios.getColorprincipal(), "El color principal", 50));
		s.setColorsecundario(Reglas.texto(cambios.getColorsecundario(), "El color secundario", 50));
		s.setLogourl(Reglas.opcional(cambios.getLogourl(), "El logo", 255)); // null quita el logo
		sr.save(s);
	}

	@Override
	@Transactional
	public void eliminar(int idsistema, int idusuario) {
		Sistemas s = Reglas.existe(sr.buscar(idsistema, idusuario).orElse(null), "El sistema");
		sr.delete(s); // borrado lógico (@SQLDelete)
	}
}
