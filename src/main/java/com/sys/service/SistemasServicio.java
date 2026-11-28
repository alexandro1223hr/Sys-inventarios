package com.sys.service;

import org.springframework.web.multipart.MultipartFile;
import com.sys.exception.NoEncontradoException;
import com.sys.interfaces.ImagenesInterfaz;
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
	@Autowired ImagenesInterfaz imagenes;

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
				null); // el logo se sube después con cambiarLogo
	}

	@Override
	@Transactional
	public void editar(int idsistema, int idusuario, Sistemas cambios) {
		if (cambios == null) throw new ReglaNegocioException("Faltan los datos del sistema");
		Sistemas s = Reglas.existe(sr.buscar(idsistema, idusuario).orElse(null), "El sistema");
		s.setNombrenegocio(Reglas.texto(cambios.getNombrenegocio(), "El nombre del negocio", 255));
		s.setColorprincipal(Reglas.texto(cambios.getColorprincipal(), "El color principal", 50));
		s.setColorsecundario(Reglas.texto(cambios.getColorsecundario(), "El color secundario", 50));
		// el logo no se toca aquí: solo cambia con cambiarLogo / quitarLogo
		sr.save(s);
	}

	// Sin @Transactional: las imágenes se borran DESPUÉS de que el borrado lógico ya se confirmó
	@Override
	public void eliminar(int idsistema, int idusuario) {
		Reglas.existe(sr.buscar(idsistema, idusuario).orElse(null), "El sistema");
		sr.deleteById(idsistema);          // borrado lógico (@SQLDelete)
		imagenes.eliminarTodo(idsistema);  // logo e imágenes de todos sus productos
	}

	// Sin @Transactional a propósito (ver ProductosServicio.cambiarImagen)
	@Override
	public Sistemas cambiarLogo(int idsistema, int idusuario, MultipartFile logo) {
		Sistemas s = Reglas.existe(sr.buscar(idsistema, idusuario).orElse(null), "El sistema");
		String anterior = s.getLogourl();

		String nueva = imagenes.subir(idsistema, "logo", logo);
		try {
			if (sr.actualizarLogo(idsistema, idusuario, nueva) == 0) throw new NoEncontradoException("El sistema no existe");
		} catch (RuntimeException e) {
			imagenes.eliminar(idsistema, nueva);
			throw e;
		}
		imagenes.eliminar(idsistema, anterior);
		return sr.buscar(idsistema, idusuario).orElse(null);
	}

	@Override
	public Sistemas quitarLogo(int idsistema, int idusuario) {
		Sistemas s = Reglas.existe(sr.buscar(idsistema, idusuario).orElse(null), "El sistema");
		sr.actualizarLogo(idsistema, idusuario, null);
		imagenes.eliminar(idsistema, s.getLogourl());
		return sr.buscar(idsistema, idusuario).orElse(null);
	}
}
