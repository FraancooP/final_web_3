package com.tpfinal.iw3.auth.filters;

import java.io.IOException;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.tpfinal.iw3.auth.model.User;
import com.tpfinal.iw3.auth.model.persistence.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JWTAuthorizationFilter extends BasicAuthenticationFilter {

    private final UserRepository userRepository;

    public JWTAuthorizationFilter(
            AuthenticationManager authenticationManager,
            UserRepository userRepository) {
        super(authenticationManager);
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain) throws IOException, ServletException {

        String header = request.getHeader(AuthConstants.AUTH_HEADER_NAME);
        String param = request.getParameter(AuthConstants.AUTH_PARAM_NAME);

        boolean byHeader = header != null
                && header.startsWith(AuthConstants.TOKEN_PREFIX);

        boolean byParam = param != null
                && param.trim().length() >= 10;

        if (!byHeader && !byParam) {
            chain.doFilter(request, response);
            return;
        }

        String token = byHeader
                ? header.substring(AuthConstants.TOKEN_PREFIX.length())
                : param;

        UsernamePasswordAuthenticationToken authentication = autenticarToken(token, userRepository);

        SecurityContextHolder.getContext().setAuthentication(authentication);
        chain.doFilter(request, response);
    }

    public static UsernamePasswordAuthenticationToken autenticarToken(
            String token,
            UserRepository userRepository) {

        if (token == null || token.isBlank()) {
            return null;
        }

        DecodedJWT jwt;

        try {
            jwt = JWT.require(
                    Algorithm.HMAC512(AuthConstants.SECRET.getBytes()))
                    .build()
                    .verify(token);
        } catch (JWTVerificationException e) {
            return null;
        }

        Long userId = jwt.getClaim("userId").asLong();
        String username = jwt.getSubject();

        if (userId == null || username == null) {
            return null;
        }

        User cuenta = userRepository.findById(userId).orElse(null);

        if (cuenta == null
                || !username.equals(cuenta.getUsername())
                || !User.VALIDATION_OK.equals(cuenta.validate())) {
            return null;
        }
        // ========================================
        // VALIDAR VERSIÓN DE LA CUENTA
        // ========================================

        Long version = jwt.getClaim(
                "versionCuenta").asLong();

        if (version == null ||
                version != cuenta.getVersionCuenta()) {

            return null;

        }

        User principal = new User();
        principal.setIdUser(cuenta.getIdUser());
        principal.setUsername(cuenta.getUsername());
        principal.setEmail(cuenta.getEmail());
        principal.setRol(cuenta.getRol());
        principal.setVersionCuenta(
                cuenta.getVersionCuenta());

        return new UsernamePasswordAuthenticationToken(
                principal,
                null,
                cuenta.getAuthorities());
    }
}