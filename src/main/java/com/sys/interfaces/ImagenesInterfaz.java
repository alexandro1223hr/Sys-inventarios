package com.sys.interfaces;

import org.springframework.web.multipart.MultipartFile;

public interface ImagenesInterfaz {
	// Valida y sube la imagen a la carpeta del negocio. Devuelve la URL https pública que se guarda en la BD
	String subir(int idsistema, String carpeta, MultipartFile archivo);
	// Borra la imagen de Cloudinary. No falla: si no puede, solo lo registra. Ignora URLs ajenas al negocio
	void eliminar(int idsistema, String url);
	// Borra todas las imágenes del negocio (al eliminar el sistema)
	void eliminarTodo(int idsistema);
}
