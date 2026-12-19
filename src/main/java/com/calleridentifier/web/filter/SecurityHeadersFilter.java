package com.calleridentifier.web.filter;

import java.io.IOException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Adds the security headers to every response (static and API) without Spring Security. Runs first so
 * that responses produced by later filters (for example 413) carry the headers too. Responses to
 * requests whose decoded, parameter-free, normalised path starts with the case-sensitive prefix {@code /api/}
 * (so {@code /%61pi/...} and {@code /api;x=1/...} count; {@code /api} and {@code /API/...} do not, and return 404
 * without personal data) also get {@code Cache-Control: no-store} (personal data, CAL-2 NFR-006), and the CSP
 * forbids native form submission ({@code form-action 'none'}); both forms are submitted with {@code fetch}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityHeadersFilter extends OncePerRequestFilter {

    static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self'; "
            + "object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Content-Security-Policy", CSP);
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "no-referrer");
        if (isApiPath(request)) {
            response.setHeader("Cache-Control", "no-store");
        }
        chain.doFilter(request, response);
    }

    /**
     * True when the decoded, path-parameter-free, normalised path starts with the (case-sensitive) {@code /api/}
     * prefix. The container has already removed {@code ;x=1} parameters, percent-decoded and normalised the path
     * into servlet path plus path info, which is what Spring MVC routes on, so {@code /%61pi/...} and
     * {@code /api;x=1/...} are treated as {@code /api/...}.
     */
    private static boolean isApiPath(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();
        String path = (servletPath == null ? "" : servletPath) + (pathInfo == null ? "" : pathInfo);
        return path.startsWith("/api/");
    }
}
