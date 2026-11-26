package com.sys.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sys.exception.ReglaNegocioException;
import com.sys.interfaces.UsuariosInterfaz;
import com.sys.model.Usuarios;
import com.sys.repository.PersonalRepositorio;
import com.sys.repository.UsuariosRepositorio;

@Service
public class UsuariosServicio implements UsuariosInterfaz {

	@Autowired UsuariosRepositorio ur;
	@Autowired PersonalRepositorio per;
	@Autowired PasswordEncoder pe;

	@Override
	@Transactional(readOnly = true)
	public Usuarios buscar(int idusuario) {
		return ur.findById(idusuario).orElse(null);
	}

	@Override
	@Transactional(readOnly = true)
	public Usuarios buscarPorCorreo(String correo) {
		if (correo == null || correo.isBlank()) return null;
		return ur.findByCorreo(correo.trim()).orElse(null);
	}

	@Override
	@Transactional
	public Usuarios registrar(String correo, String contrasena) {
		String c = Reglas.correo(correo);
		// El mismo correo no puede ser dueño y empleado: el login sería ambiguo
		if (ur.findByCorreo(c).isPresent() || per.findByCorreo(c).isPresent()) {
			throw new ReglaNegocioException("El correo ya está registrado");
		}
		Usuarios u = new Usuarios();
		u.setCorreo(c);
		if (contrasena != null) u.setContrasena(pe.encode(Reglas.contrasena(contrasena))); // null = cuenta de Google
		return ur.save(u);
	}

	@Override
	@Transactional
	public void cambiarContrasena(int idusuario, String nueva) {
		Usuarios u = Reglas.existe(ur.findById(idusuario).orElse(null), "El usuario");
		u.setContrasena(pe.encode(Reglas.contrasena(nueva)));
		ur.save(u);
	}
}
