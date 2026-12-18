package com.sys.alertas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AlertasStockServicioTest {

	@Test
	void avisaSoloCuandoCruzaElMinimo() {
		assertTrue(AlertasStockServicio.cruzoElMinimo(6, 5, 5));   // llega justo al mínimo
		assertTrue(AlertasStockServicio.cruzoElMinimo(10, 2, 5));  // baja de golpe por debajo
		assertFalse(AlertasStockServicio.cruzoElMinimo(4, 3, 5));  // ya estaba bajo: no se repite
		assertFalse(AlertasStockServicio.cruzoElMinimo(10, 8, 5)); // sigue por encima
		assertFalse(AlertasStockServicio.cruzoElMinimo(3, 9, 5));  // una entrada que lo sube
		assertFalse(AlertasStockServicio.cruzoElMinimo(null, 2, 5));
		assertFalse(AlertasStockServicio.cruzoElMinimo(10, 2, null));
	}

	@Test
	void convierteLaConsultaDeStocksEnMapa() {
		Map<Integer, Integer> m = AlertasStockServicio.aMapa(List.of(new Object[] { 1, 7 }, new Object[] { 2, 0 }));
		assertEquals(Map.of(1, 7, 2, 0), m);
	}
}
