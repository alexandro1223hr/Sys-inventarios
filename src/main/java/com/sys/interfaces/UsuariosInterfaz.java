package com.sys.interfaces;

import com.sys.model.Usuarios;

// Usuarios no tiene columna eliminado, por eso no hay eliminar()
public interface UsuariosInterfaz {
	Usuarios buscar(int idusuario);                         // null si no existe
	Usuarios buscarPorCorreo(String correo);                // login; null si no existe
	Usuarios registrar(String correo, String contrasena);   // contrasena null = cuenta de Google; el servicio la guarda con hash
	void cambiarContrasena(int idusuario, String nueva);
}
