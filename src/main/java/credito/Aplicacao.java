package credito;

import credito.aplicacao.AvaliarCredito;
import credito.dominio.Motor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Aplicacao {

    public static void main(String[] args) {
        SpringApplication.run(Aplicacao.class, args);
    }

    @Bean
    AvaliarCredito avaliarCredito(Motor motor, AvaliarCredito.RegistroMetricasAvaliacao registroMetricas) {
        return new AvaliarCredito(motor, registroMetricas);
    }
}
