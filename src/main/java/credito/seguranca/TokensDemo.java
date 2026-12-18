package credito.seguranca;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Configuration(proxyBeanMethods = false)
@Profile("demo")
class TokensDemo {

    static final String EMISSOR = "https://demo.invalid";
    static final String AUDIENCIA = "rotativo";

    private static final Duration VALIDADE_TOKEN = Duration.ofMinutes(30);
    private static final int TAMANHO_CHAVE_RSA = 2048;

    @Bean
    KeyPair chavesDemo() throws Exception {
        KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
        gerador.initialize(TAMANHO_CHAVE_RSA);

        return gerador.generateKeyPair();
    }

    @Bean
    JwtDecoder decoderDemo(KeyPair chaves) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) chaves.getPublic()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(EMISSOR),
                        new JwtClaimValidator<List<String>>("aud", this::audienciaValida),
                        new JwtClaimValidator<Instant>("exp", Objects::nonNull)));

        return decoder;
    }

    private boolean audienciaValida(List<String> audiencias) {
        return audiencias != null && audiencias.contains(AUDIENCIA);
    }

    @Bean
    JwtEncoder emissorDemo(KeyPair chaves) {
        RSAKey chave =
                new RSAKey.Builder((RSAPublicKey) chaves.getPublic())
                        .privateKey((RSAPrivateKey) chaves.getPrivate())
                        .build();

        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(chave)));
    }

    static String emitir(JwtEncoder encoder, String escopos) {
        Instant agora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(EMISSOR)
            .audience(List.of(AUDIENCIA))
            .subject("cliente-demo")
            .issuedAt(agora)
            .expiresAt(agora.plus(VALIDADE_TOKEN))
            .claim("scope", escopos)
            .build();

        return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
            name = "credito.demo.arquivos",
            havingValue = "true",
            matchIfMissing = true)
    ApplicationRunner arquivos(JwtEncoder encoder) {
        return args -> {
            Path pasta = Files.createTempDirectory("rotativo-demo-");
            Files.writeString(pasta.resolve("individual.txt"), emitir(encoder, "credit.evaluate"));
            Files.writeString(pasta.resolve("metricas.txt"), emitir(encoder, "metrics.read"));
            Files.writeString(
                    pasta.resolve("completo.txt"), emitir(encoder, "credit.evaluate credit.batch"));
            System.out.println(
                    "Tokens demo ("
                            + VALIDADE_TOKEN.toMinutes()
                            + " min) em "
                            + pasta.toAbsolutePath());
        };
    }
}
