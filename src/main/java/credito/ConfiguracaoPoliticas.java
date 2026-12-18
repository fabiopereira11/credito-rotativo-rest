package credito;

import credito.dominio.Motor;
import credito.dominio.PoliticaCreditoV1;
import credito.dominio.PoliticaCreditoV2;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ConfiguracaoPoliticas {

    @Bean
    Motor motor(@Value("${credito.politica}") String versao) {
        switch (versao) {
            case "sim-v1":
                return PoliticaCreditoV1.criar();
            case "sim-v2":
                return PoliticaCreditoV2.criar();
            default:
                throw new IllegalArgumentException("Política de crédito desconhecida");
        }
    }
}
