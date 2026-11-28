package com.sys.cloudinary;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Operaciones sobre URLs de Cloudinary. No hacen llamadas de red. */
public final class CloudinaryUrl {

	private static final String MARCA = "/image/upload/";
	private static final Pattern CON_VERSION = Pattern.compile("^(?:.*?/)?v\\d+/(.+)$");

	private CloudinaryUrl() {}

	/**
	 * Variante de la misma imagen, transformada por el CDN al pedirla (no se guarda nada nuevo).
	 * Ej.: variante(url, "c_limit,w_400,f_auto,q_auto") para una miniatura liviana.
	 * Devuelve la URL sin cambios si no es de Cloudinary, y null si la URL es null.
	 */
	public static String variante(String url, String transformacion) {
		if (url == null) return null;
		int i = url.indexOf(MARCA);
		if (i < 0) return url;
		int fin = i + MARCA.length();
		return url.substring(0, fin) + transformacion + "/" + url.substring(fin);
	}

	/** public_id (sin versión ni extensión) de una imagen de ESTE cloud; null si la URL no es de este cloud. */
	public static String publicId(String url, String cloud) {
		if (url == null) return null;
		String prefijo = "https://res.cloudinary.com/" + cloud + MARCA;
		if (!url.startsWith(prefijo)) return null;
		String resto = url.substring(prefijo.length());
		Matcher m = CON_VERSION.matcher(resto);
		if (m.matches()) resto = m.group(1);
		resto = resto.replaceFirst("\\.[A-Za-z0-9]+$", "");
		return resto.isEmpty() ? null : resto;
	}
}