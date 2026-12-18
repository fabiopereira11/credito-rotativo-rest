package credito.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.UUID;

@io.swagger.v3.oas.annotations.security.SecurityScheme(
        name = "jwt",
        type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info =
                @Info(
                        title = "Simulador de crédito rotativo",
                        version = "v1",
                        description ="Use apenas dados fictícios. Valores em reais. A simulação não"
                                    + " reserva limite nem movimenta dinheiro."))
class DocumentacaoApi {

    record Problema(
            String type,
            String title,
            int status,
            String detail,
            String instance,
            String code,
            List<String> fields,
            List<ErrosApi.Violacao> errors,
            UUID errorId) {}
}
