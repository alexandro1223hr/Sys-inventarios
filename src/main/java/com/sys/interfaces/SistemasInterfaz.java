package com.sys.interfaces;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import com.sys.model.Sistemas;

// idusuario siempre sale del usuario autenticado, nunca del cuerpo de la petición
public interface SistemasInterfaz {
	List<Sistemas> listar(int idusuario);
	Sistemas buscarActual(int idsistema);                           // para el personal: datos del sistema al que pertenece; null si no existe
	Sistemas buscar(int idsistema, int idusuario);                  // null si no existe
	int crear(int idusuario, Sistemas s);                           // usa pa_crear_sistema (crea módulos y campos predefinidos); devuelve idsistema
	void editar(int idsistema, int idusuario, Sistemas cambios);    // nombre, colores y logo
	void eliminar(int idsistema, int idusuario);                    // borrado lógico

	// Sube el logo, guarda su URL y borra el anterior de Cloudinary. Todo en un solo paso
	Sistemas cambiarLogo(int idsistema, int idusuario, MultipartFile logo);
	Sistemas quitarLogo(int idsistema, int idusuario);              // borra el logo y deja la URL en null
}
