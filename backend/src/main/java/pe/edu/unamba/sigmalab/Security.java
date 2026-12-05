package pe.edu.unamba.sigmalab;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class Security {
  @Bean
  static PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  static void json(HttpServletResponse r, int status, String code, String message)
      throws IOException {
    r.setStatus(status);
    r.setContentType("application/json;charset=UTF-8");
    r.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
  }

  @Bean
  SecurityFilterChain filterChain(HttpSecurity http, Identity users) throws Exception {
    http.authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/",
                        "/index.html",
                        "/assets/**",
                        "/main-*.js",
                        "/chunk-*.js",
                        "/polyfills-*.js",
                        "/styles-*.css",
                        "/media/**",
                        "/favicon.ico",
                        "/api/v1/auth/csrf",
                        "/api/v1/auth/login",
                        "/api/v1/auth/redeem-reset",
                        "/error")
                    .permitAll()
                    .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .requestCache(c -> c.disable())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                        (q, r, x) ->
                            json(r, 401, "UNAUTHENTICATED", "Inicie sesión para continuar."))
                    .accessDeniedHandler(
                        (q, r, x) ->
                            json(
                                r,
                                403,
                                "FORBIDDEN",
                                "No tiene permiso o la sesión del formulario venció.")))
        .formLogin(
            f ->
                f.loginProcessingUrl("/api/v1/auth/login")
                    .successHandler(
                        (q, r, a) -> {
                          users.audit(a.getName(), "LOGIN", "session", "");
                          json(r, 200, "OK", "Sesión iniciada.");
                        })
                    .failureHandler(
                        (q, r, x) -> {
                          users.audit("anonymous", "LOGIN_FAILED", "session", "");
                          json(r, 401, "INVALID_CREDENTIALS", "Usuario o clave incorrectos.");
                        }))
        .logout(
            l ->
                l.logoutUrl("/api/v1/auth/logout")
                    .addLogoutHandler(
                        (q, r, a) -> {
                          if (a != null) users.audit(a.getName(), "LOGOUT", "session", "");
                        })
                    .logoutSuccessHandler((q, r, a) -> r.setStatus(204))
                    .deleteCookies("JSESSIONID"))
        .headers(
            h ->
                h.contentSecurityPolicy(
                    c ->
                        c.policyDirectives(
                            "default-src 'self'; script-src 'self'; style-src 'self'; img-src"
                                + " 'self' data:; connect-src 'self'; frame-ancestors 'none';"
                                + " base-uri 'self'; form-action 'self'")))
        .addFilterBefore(new RateLimit(), UsernamePasswordAuthenticationFilter.class)
        .addFilterBefore(new AccountGuard(users), AuthorizationFilter.class);
    return http.build();
  }

  static class AccountGuard extends OncePerRequestFilter {
    final Identity users;

    AccountGuard(Identity u) {
      users = u;
    }

    protected void doFilterInternal(HttpServletRequest q, HttpServletResponse r, FilterChain c)
        throws ServletException, IOException {
      var a = SecurityContextHolder.getContext().getAuthentication();
      if (q.getRequestURI().startsWith("/api/")
          && a != null
          && a.getPrincipal() instanceof Identity.Principal p) {
        Identity.Account current = users.byName(p.getUsername());
        if (!current.active() || current.version() != p.version) {
          SecurityContextHolder.clearContext();
          if (q.getSession(false) != null) q.getSession(false).invalidate();
          json(r, 401, "SESSION_REVOKED", "La cuenta cambió. Inicie sesión nuevamente.");
          return;
        }
        Set<String> allowed =
            Set.of(
                "/api/v1/auth/me",
                "/api/v1/auth/csrf",
                "/api/v1/auth/change-password",
                "/api/v1/auth/logout");
        if (current.mustChange() && !allowed.contains(q.getRequestURI())) {
          json(r, 428, "PASSWORD_CHANGE_REQUIRED", "Debe cambiar la clave inicial.");
          return;
        }
      }
      c.doFilter(q, r);
    }
  }

  static class RateLimit extends OncePerRequestFilter {
    record Window(long minute, int count) {}

    final Map<String, Window> windows = new ConcurrentHashMap<>();

    protected void doFilterInternal(HttpServletRequest q, HttpServletResponse r, FilterChain c)
        throws ServletException, IOException {
      if (q.getMethod().equals("POST")
          && Set.of(
                  "/api/v1/auth/login", "/api/v1/auth/redeem-reset", "/api/v1/auth/change-password")
              .contains(q.getRequestURI())) {
        long minute = Instant.now().getEpochSecond() / 60;
        windows.entrySet().removeIf(e -> e.getValue().minute() < minute);
        String key = q.getRemoteAddr() + ":" + q.getRequestURI();
        if (windows.size() >= 10000 && !windows.containsKey(key)) {
          json(r, 429, "RATE_LIMIT", "Intente nuevamente en un minuto.");
          return;
        }
        Window w =
            windows.compute(
                key,
                (k, v) ->
                    new Window(minute, v == null || v.minute() != minute ? 1 : v.count() + 1));
        if (w.count() > 20) {
          r.setHeader("Retry-After", "60");
          json(r, 429, "RATE_LIMIT", "Demasiados intentos. Espere un minuto.");
          return;
        }
      }
      c.doFilter(q, r);
    }
  }
}
