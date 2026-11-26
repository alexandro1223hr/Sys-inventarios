package com.sys.model;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Solo lectura: se crea con pa_registrar_venta_completa
@Immutable
@Getter
@Setter
@Entity
@Table(name = "detalleventas")
public class Detalleventas {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long iddetalle;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idventa")
	private Ventas venta;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idproducto")
	private Productos producto;

	private Integer cantidad;
	private BigDecimal preciounitario; // precio al momento de la venta
}