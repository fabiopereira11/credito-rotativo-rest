package credito.seguranca;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
class SegurancaApi {

    private static final String API = "/api/v1/credit-evaluations";

    private static final String ESCOPO_AVALIAR = "SCOPE_credit.evaluate";
    private static final String ESCOPO_LOTE = "SCOPE_credit.batch";
    private static final String ESCOPO_METRICAS = "SCOPE_metrics.read";

    @Bean
    SecurityFilterChain configurarSeguranca(HttpSecurity http, JwtDecoder decoder, Environment ambiente, ObjectMapper mapper)
            throws Exception {

        configurarSessao(http);
        configurarAutorizacao(http, ambiente);
        configurarAutenticacaoJwt(http, decoder, mapper);

        return http.build();
    }

    private void configurarSessao(HttpSecurity http) throws Exception {
        http.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        // Apenas Bearer explícito, sem cookies de autenticação ou login por formulário.
        http.csrf(csrf -> csrf.disable());
    }

    private void configurarAutorizacao(HttpSecurity http, Environment ambiente) throws Exception {
        http.authorizeHttpRequests(auth -> {
                    if (ambiente.acceptsProfiles(Profiles.of("demo"))) {
                        auth.requestMatchers(
                                        HttpMethod.GET,
                                        "/swagger-ui/**",
                                        "/swagger-ui.html",
                                        "/v3/api-docs",
                                        "/v3/api-docs/**",
                                        "/v3/api-docs.yaml")
                                .permitAll();
                    }
                    auth.requestMatchers(
                                    HttpMethod.GET,
                                    "/actuator/health",
                                    "/actuator/health/liveness",
                                    "/actuator/health/readiness")
                            .permitAll();
                    auth.requestMatchers(
                                    HttpMethod.GET,
                                    "/actuator/metrics",
                                    "/actuator/metrics/**",
                                    "/actuator/prometheus")
                            .hasAuthority(ESCOPO_METRICAS);
                    auth.requestMatchers(API + "/batch").hasAuthority(ESCOPO_LOTE);
                    auth.requestMatchers(API).hasAuthority(ESCOPO_AVALIAR);
                    auth.anyRequest().denyAll();
                });
    }

    private void configurarAutenticacaoJwt(HttpSecurity http, JwtDecoder decoder, ObjectMapper mapper) throws Exception {
        http.oauth2ResourceServer(
                oauth ->
                        oauth.jwt(jwt -> jwt.decoder(decoder))
                                .authenticationEntryPoint(
                                        (request, response, exception) ->
                                                responderErro(
                                                        mapper, response, HttpStatus.UNAUTHORIZED))
                                .accessDeniedHandler(
                                        (request, response, exception) ->
                                                responderErro(
                                                        mapper, response, HttpStatus.FORBIDDEN)));
    }

    private void responderErro(ObjectMapper mapper, HttpServletResponse response, HttpStatus status) throws IOException {

        boolean faltaTokenValido = status == HttpStatus.UNAUTHORIZED;
        String id = UUID.randomUUID().toString();

        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        response.setHeader("X-Error-Id", id);
        response.setHeader("WWW-Authenticate", faltaTokenValido ? "Bearer" : "Bearer error=\"insufficient_scope\"");

        mapper.writeValue(
                response.getOutputStream(),
                Map.of(
                        "type",
                        "urn:rotativo:problema:acesso-" + status.value(),
                        "title",
                        faltaTokenValido ? "Autenticação necessária" : "Permissão insuficiente",
                        "status",
                        status.value(),
                        "errorId",
                        id,
                        "code",
                        faltaTokenValido ? "UNAUTHORIZED" : "FORBIDDEN"));
    }
}
