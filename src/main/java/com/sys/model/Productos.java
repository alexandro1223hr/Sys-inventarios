package com.sys.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.annotations.SQLDelete;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "productos")
@SQLDelete(sql = "UPDATE productos SET eliminado = true WHERE idproducto = ?")
public class Productos {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idproducto;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	private String nombreproducto;
	private BigDecimal precio;

	// Solo lectura: el stock únicamente cambia con pa_movimiento_inventario
	@Column(insertable = false, updatable = false)
	private Integer stock;

	private Integer stockminimo = 0;
	private LocalDate fechavencimiento;
	private String lote;
	private String codigoqr;
	private String imagenurl;
	private boolean eliminado = false;
}