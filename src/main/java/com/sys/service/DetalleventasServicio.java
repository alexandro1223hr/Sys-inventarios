package com.sys.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.interfaces.DetalleventasInterfaz;
import com.sys.model.Detalleventas;
import com.sys.repository.DetalleventasRepositorio;

@Service
public class DetalleventasServicio implements DetalleventasInterfaz {

	@Autowired DetalleventasRepositorio dr;

	@Override
	@Transactional(readOnly = true)
	public List<Detalleventas> listar(long idventa, int idsistema) {
		return dr.listar(idventa, idsistema);
	}
}
