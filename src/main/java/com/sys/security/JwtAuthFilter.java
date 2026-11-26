package com.sys.security;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

	@Autowired private JwtUtil jwtUtil;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		String header = request.getHeader("Authorization");

		// Sin Bearer se deja pasar sin autenticar: la ruta decide si es pública o exige token
		if (header != null && header.startsWith("Bearer ")) {
			UsuarioAutenticado u = jwtUtil.leer(header.substring(7));
			if (u != null) {
				// La identidad sale del token, sin consultar la base de datos aquí.
				// ROLE_DUENO o ROLE_PERSONAL; los permisos por módulo se verifican en cada endpoint (Acceso)
				var auth = new UsernamePasswordAuthenticationToken(u, null,
						List.of(new SimpleGrantedAuthority("ROLE_" + u.tipo())));
				SecurityContextHolder.getContext().setAuthentication(auth);
			}
		}
		filterChain.doFilter(request, response);
	}
}
