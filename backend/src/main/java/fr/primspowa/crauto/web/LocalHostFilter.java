package fr.primspowa.crauto.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;

/**
 * Refuse les requêtes adressées à un autre nom que la machine locale, pour qu'un site
 * web ne puisse pas atteindre l'API par « DNS rebinding ».
 */
@Component
public class LocalHostFilter extends OncePerRequestFilter {

    private final Set<String> allowed;

    public LocalHostFilter(@Value("${crauto.allowed-hosts:localhost,127.0.0.1}") String hosts) {
        this.allowed = Set.copyOf(Arrays.asList(hosts.split(",")));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!allowed.contains(request.getServerName())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }
}
