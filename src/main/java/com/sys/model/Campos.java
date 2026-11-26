package com.sys.model;

import org.hibernate.annotations.SQLDelete;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "campos")
@SQLDelete(sql = "UPDATE campos SET eliminado = true WHERE idcampo = ?")
public class Campos {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idcampo;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idmodulo")
	private Modulos modulo;

	private String nombrecampo;
	private String tipocampo; // texto | numero | decimal | fecha | imagen
	private String columna;   // campo de módulo predefinido: columna física. null = personalizado
	private boolean ocultable = false;
	private boolean visible = true;
	private boolean filtrable = false;
	private Integer orden = 0;
	private boolean eliminado = false;
}