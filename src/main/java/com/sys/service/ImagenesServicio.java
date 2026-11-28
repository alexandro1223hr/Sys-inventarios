package com.sys.service;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.cloudinary.utils.ObjectUtils;
import com.sys.cloudinary.CloudinaryUrl;
import com.sys.exception.ReglaNegocioException;
import com.sys.exception.ServicioExternoException;
import com.sys.interfaces.ImagenesInterfaz;

/**
 * Imágenes en Cloudinary, con entrega pública por CDN. Cada negocio tiene su carpeta:
 *   {raiz}/{idsistema}/logo/{uuid}   y   {raiz}/{idsistema}/productos/{uuid}
 * El nombre es un UUID: la URL no se puede adivinar aunque sea pública.
 * No es @Transactional a propósito: una subida lenta no debe retener una conexión de la base de datos.
 */
@Service
public class ImagenesServicio implements ImagenesInterfaz {

	private static final Logger log = LoggerFactory.getLogger(ImagenesServicio.class);
	private static final long MAX_BYTES = 5L * 1024 * 1024;

	@Autowired Cloudinary cloudinary;
	@Value("${cloudinary.cloud-name}") String cloud;
	@Value("${cloudinary.carpeta-raiz:inventarios}") String raiz;

	@Override
	@SuppressWarnings("rawtypes")
	public String subir(int idsistema, String carpeta, MultipartFile archivo) {
		if (archivo == null || archivo.isEmpty()) throw new ReglaNegocioException("Falta la imagen");
		if (archivo.getSize() > MAX_BYTES) throw new ReglaNegocioException("La imagen supera el tamaño máximo de 5 MB");

		byte[] bytes;
		try {
			bytes = archivo.getBytes();
		} catch (IOException e) {
			throw new ReglaNegocioException("No se pudo leer la imagen");
		}
		if (formato(bytes) == null) throw new ReglaNegocioException("Solo se aceptan imágenes JPG, PNG o WebP");

		String publicId = raiz + "/" + idsistema + "/" + carpeta + "/" + UUID.randomUUID();
		try {
			Map<?, ?> r = cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
					"public_id", publicId,
					"resource_type", "image",
					"allowed_formats", "jpg,png,webp", // segunda validación, del lado de Cloudinary
					// Se guarda ya reducida (máx. 1600 px): una foto de 5 MB no se sirve tal cual
					"transformation", new Transformation().width(1600).height(1600).crop("limit").quality("auto")));
			String url = (String) r.get("secure_url");
			if (url == null) throw new ServicioExternoException("No se pudo guardar la imagen. Intenta de nuevo");
			return url;
		} catch (IOException | RuntimeException e) {
			if (e instanceof ServicioExternoException) throw (ServicioExternoException) e;
			log.error("Falló la subida a Cloudinary ({}): {}", publicId, e.getMessage());
			throw new ServicioExternoException("No se pudo guardar la imagen. Intenta de nuevo");
		}
	}

	@Override
	public void eliminar(int idsistema, String url) {
		String publicId = CloudinaryUrl.publicId(url, cloud);
		if (publicId == null) return; // vacía, o no es de este cloud
		if (!publicId.startsWith(raiz + "/" + idsistema + "/")) {
			log.warn("Se ignoró el borrado de una imagen que no es del sistema {}: {}", idsistema, publicId);
			return; // nunca se borra una imagen de otro negocio
		}
		try {
			cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", "image", "invalidate", true));
		} catch (IOException | RuntimeException e) {
			log.warn("No se pudo borrar la imagen {}: {}", publicId, e.getMessage()); // queda huérfana, pero el flujo sigue
		}
	}

	@Override
	public void eliminarTodo(int idsistema) {
		String prefijo = raiz + "/" + idsistema + "/";
		try {
			for (int i = 0; i < 20; i++) { // cada llamada borra hasta 1000 imágenes; "partial" indica que quedan más
				Map<?, ?> r = cloudinary.api().deleteResourcesByPrefix(prefijo,
						ObjectUtils.asMap("resource_type", "image", "invalidate", true));
				if (!Boolean.TRUE.equals(r.get("partial"))) break;
			}
		} catch (Exception e) {
			log.warn("No se pudieron borrar las imágenes del sistema {}: {}", idsistema, e.getMessage());
		}
	}

	/** Detecta el formato por los primeros bytes: no se confía en la extensión ni en el Content-Type del cliente. */
	static String formato(byte[] b) {
		if (b == null) return null;
		if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "jpg";
		if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
				&& b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) return "png";
		if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
				&& b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "webp";
		return null;
	}
}