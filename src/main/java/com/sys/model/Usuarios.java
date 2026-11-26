package com.sys.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "usuarios")
public class Usuarios {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer idusuario;

	private String correo;

	@JsonIgnore
	private String contrasena; // null si inicia sesión con Google

	@CreationTimestamp
	@Column(updatable = false)
	private Instant fechacreacion;

	@OneToMany(mappedBy = "usuario")
	private List<Sistemas> sistemas = new ArrayList<>();
}