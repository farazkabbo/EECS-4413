package ca.yorku.eecs4413.fritzev.config; 

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration; 
import org.springframework.security.config.annotation.web.builders.HttpSecurity; 
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer; 
import org.springframework.security.config.Customizer;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.SecurityFilterChain; 
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository; 
import org.springframework.http.HttpMethod;

@Configuration 
public class SecurityConfig { 
    // The CSRF cookie uses the same SameSite/Secure settings as the session cookie, so it is still sent when the front end and API are on different domains in the cloud.
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            @Value("${server.servlet.session.cookie.same-site:lax}") String sameSite,
            @Value("${server.servlet.session.cookie.secure:false}") boolean secure) throws Exception {
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(cookie -> cookie.sameSite(sameSite).secure(secure));
        http
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/orders/**").authenticated()
                .requestMatchers("/api/checkout/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/vehicles/*/reviews/eligibility").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/vehicles/*/reviews").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/test-drives").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/test-drives/mine").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/test-drives/*").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/vehicles/**", "/api/test-drives/*/test-drive-slots").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/events", "/api/recommendations/**", "/api/chat",
                        "/api/calculators/**", "/api/vehicles/*/savings", "/api/vehicles/*/savings-estimate",
                        "/api/configurations/price", "/api/vehicles/*/configuration").permitAll()
                .requestMatchers("/api/cart/**").permitAll()
                .anyRequest().permitAll())
            .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .formLogin(AbstractHttpConfigurer::disable) 
            .httpBasic(AbstractHttpConfigurer::disable)
            .addFilterAfter(new SessionAuthenticationFilter(), SecurityContextHolderFilter.class);
        return http.build(); 
    } 
} 
