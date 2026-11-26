package com.sys.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "registrosindice")
public class Registrosindice {
	@EmbeddedId
	private Registrosindiceid id = new Registrosindiceid();

	@MapsId("idregistro")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idregistro")
	private Registros registro;

	@MapsId("idcampo")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idcampo")
	private Campos campo;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idmodulo")
	private Modulos modulo;

	// Se llena UNO solo, según Campos.tipocampo
	private String valortexto;
	private BigDecimal valornumero;
	private LocalDateTime valorfecha;
}