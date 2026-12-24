package it.russello.contocorrente.delivery;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

@SpringBootApplication(scanBasePackages = "it.russello.contocorrente")
@AutoConfigurationPackage(basePackages = "it.russello.contocorrente")
@OpenAPIDefinition(
        info = @Info(title = "API Conto Corrente",
                version = "1.0",
                description = "API REST per la gestione di persone, conti corrente e transazioni"))
public class ContocorrenteApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContocorrenteApplication.class, args);
    }

    @Bean
    public RestClient restClient(RestClient.Builder builder) {
        return builder.build();
    }
}
