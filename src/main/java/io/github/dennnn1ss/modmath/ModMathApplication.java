package io.github.dennnn1ss.modmath;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Modular Math API", version = "1.0"))
public class ModMathApplication {
    public static void main(String[] args) {
        SpringApplication.run(ModMathApplication.class, args);
    }
}
