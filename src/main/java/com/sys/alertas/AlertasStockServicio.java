package com.sys.alertas;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import com.sys.model.Productos;
import com.sys.model.Sistemas;
import com.sys.repository.ProductosRepositorio;
import com.sys.repository.SistemasRepositorio;

/**
 * Avisa por correo al dueño cuando un producto llega a su stock mínimo.
 *
 * Solo avisa cuando el producto CRUZA el mínimo (antes estaba por encima y ahora
 * está en el mínimo o por debajo); si ya estaba bajo, no se repite el correo en
 * cada venta. Corre en segundo plano y después de confirmarse la transacción, así
 * la venta no espera al correo ni falla si el correo falla.
 */
@Service
public class AlertasStockServicio {

	private static final Logger log = LoggerFactory.getLogger(AlertasStockServicio.class);

	private final ProductosRepositorio productos;
	private final SistemasRepositorio sistemas;
	private final CorreoServicio correo;
	private final String urlPanel;

	public AlertasStockServicio(ProductosRepositorio productos, SistemasRepositorio sistemas,
			CorreoServicio correo, @Value("${alertas.correo.url-panel:}") String urlPanel) {
		this.productos = productos;
		this.sistemas = sistemas;
		this.correo = correo;
		this.urlPanel = urlPanel;
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	@Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
	public void alCambiarStock(StockCambiadoEvento e) {
		try {
			List<Productos> bajos = new ArrayList<>();
			for (Productos p : productos.findAllById(e.stockAntes().keySet())) {
				if (p.isEliminado() || !p.getSistema().getIdsistema().equals(e.idsistema())) continue;
				if (cruzoElMinimo(e.stockAntes().get(p.getIdproducto()), p.getStock(), p.getStockminimo())) {
					bajos.add(p);
				}
			}
			if (bajos.isEmpty()) return;

			Sistemas s = sistemas.findById(e.idsistema()).orElse(null);
			if (s == null || s.getUsuario() == null || s.getUsuario().getCorreo() == null) return;

			String asunto = bajos.size() == 1
					? "Stock bajo: " + bajos.get(0).getNombreproducto() + " — " + s.getNombrenegocio()
					: bajos.size() + " productos con stock bajo — " + s.getNombrenegocio();
			correo.enviar(s.getUsuario().getCorreo(), asunto, html(s.getNombrenegocio(), bajos));
		} catch (Exception ex) {
			log.warn("No se pudo revisar las alertas de stock del sistema {}: {}", e.idsistema(), ex.getMessage());
		}
	}

	/** Antes estaba por encima del mínimo y ahora está en el mínimo o por debajo. */
	static boolean cruzoElMinimo(Integer antes, Integer ahora, Integer minimo) {
		if (antes == null || ahora == null || minimo == null) return false;
		return antes > minimo && ahora <= minimo;
	}

	private String html(String negocio, List<Productos> bajos) {
		StringBuilder filas = new StringBuilder();
		for (Productos p : bajos) {
			filas.append("<tr>")
					.append("<td style=\"padding:8px 12px;border-bottom:1px solid #e5e7eb\">")
					.append(HtmlUtils.htmlEscape(p.getNombreproducto())).append("</td>")
					.append("<td style=\"padding:8px 12px;border-bottom:1px solid #e5e7eb;text-align:right;color:#dc2626;font-weight:bold\">")
					.append(p.getStock()).append("</td>")
					.append("<td style=\"padding:8px 12px;border-bottom:1px solid #e5e7eb;text-align:right\">")
					.append(p.getStockminimo()).append("</td>")
					.append("</tr>");
		}
		String boton = urlPanel == null || urlPanel.isBlank() ? ""
				: "<p style=\"margin:20px 0 0\"><a href=\"" + HtmlUtils.htmlEscape(urlPanel)
						+ "\" style=\"background:#1d4ed8;color:#fff;padding:10px 18px;border-radius:999px;text-decoration:none;font-weight:bold\">Abrir CuadraStock</a></p>";
		return """
				<div style="font-family:Arial,sans-serif;color:#111827;max-width:560px">
				  <h2 style="margin:0 0 8px">Productos con stock bajo</h2>
				  <p style="margin:0 0 16px">En <b>%s</b>, estos productos llegaron a su stock mínimo. Conviene reponerlos pronto.</p>
				  <table style="border-collapse:collapse;width:100%%;font-size:14px">
				    <thead><tr style="background:#f3f4f6">
				      <th style="padding:8px 12px;text-align:left">Producto</th>
				      <th style="padding:8px 12px;text-align:right">Stock</th>
				      <th style="padding:8px 12px;text-align:right">Mínimo</th>
				    </tr></thead>
				    <tbody>%s</tbody>
				  </table>
				  %s
				  <p style="margin:24px 0 0;font-size:12px;color:#6b7280">Este aviso se envía una vez cada vez que un producto baja a su mínimo.</p>
				</div>
				""".formatted(HtmlUtils.htmlEscape(negocio), filas, boton);
	}

	/** Lee el stock actual de los productos, para guardarlo antes de un cambio. */
	public static Map<Integer, Integer> aMapa(List<Object[]> filas) {
		Map<Integer, Integer> m = new java.util.HashMap<>();
		for (Object[] f : filas) m.put((Integer) f[0], (Integer) f[1]);
		return m;
	}
}
