package ca.yorku.eecs4413.fritzev.config;

import ca.yorku.eecs4413.fritzev.controller.SessionAuth;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Exposes the legacy session identity to Spring Security's request authorization rules. */
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            Object id = session.getAttribute(SessionAuth.USER_ID);
            Object role = session.getAttribute(SessionAuth.ROLE);
            if (id instanceof Long userId && role instanceof String roleName
                    && ("CUSTOMER".equals(roleName) || "ADMIN".equals(roleName))) {
                var authentication = UsernamePasswordAuthenticationToken.authenticated(
                        userId.toString(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + roleName)));
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            }
        }
        chain.doFilter(request, response);
    }
}
