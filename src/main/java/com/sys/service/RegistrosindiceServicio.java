package com.sys.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.RegistrosindiceInterfaz;
import com.sys.model.Campos;
import com.sys.model.Registros;
import com.sys.repository.CamposRepositorio;
import com.sys.repository.RegistrosRepositorio;
import com.sys.repository.RegistrosindiceRepositorio;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class RegistrosindiceServicio implements RegistrosindiceInterfaz {

	private static final int LOTE = 500;

	@Autowired CamposRepositorio cr;
	@Autowired RegistrosRepositorio rr;
	@Autowired RegistrosindiceRepositorio rir;
	@PersistenceContext EntityManager em;

	@Override
	@Transactional
	public void indexarCampo(int idcampo, int idsistema) {
		Campos c = Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo");
		if (c.getColumna() != null || !c.isFiltrable()) throw new ReglaNegocioException("El campo no es filtrable");
		int idmodulo = c.getModulo().getIdmodulo();
		String clave = String.valueOf(idcampo);

		rir.eliminarPorCampo(idcampo); // parte de cero: repetir el proceso no duplica filas

		long desde = 0L;
		while (true) {
			List<Registros> lote = rr.lote(idmodulo, desde, PageRequest.of(0, LOTE));
			if (lote.isEmpty()) break;

			Campos campo = Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo"); // se recarga: el contexto se limpia en cada lote
			for (Registros r : lote) {
				Object v = r.getDatos().get(clave);
				if (v != null) em.persist(Indexador.nueva(r, campo, v));
			}
			desde = lote.get(lote.size() - 1).getIdregistro();
			em.flush(); // escribe el lote y libera memoria
			em.clear();
		}
	}

	@Override
	@Transactional
	public void quitarCampo(int idcampo, int idsistema) {
		Reglas.existe(cr.buscar(idcampo, idsistema).orElse(null), "El campo"); // valida que sea del sistema
		rir.eliminarPorCampo(idcampo);
	}
}
