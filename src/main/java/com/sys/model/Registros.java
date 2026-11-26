package com.sys.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "registros")
@SQLDelete(sql = "UPDATE registros SET eliminado = true WHERE idregistro = ?")
public class Registros {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long idregistro;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idsistema")
	private Sistemas sistema;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "idmodulo")
	private Modulos modulo;

	@JdbcTypeCode(SqlTypes.JSON)
	private Map<String, Object> datos = new HashMap<>(); // {"idcampo": valor}

	private boolean eliminado = false;

	@CreationTimestamp
	@Column(updatable = false)
	private Instant fechacreacion;

	@UpdateTimestamp
	private Instant fechaactualizacion;

	// Se guardan junto al registro; si quitas un elemento de la lista, su fila se borra
	@OneToMany(mappedBy = "registro", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Registrosindice> indice = new ArrayList<>();

	public void agregarindice(Registrosindice i) {
		i.setRegistro(this);
		i.setModulo(this.modulo);
		indice.add(i);
	}
}