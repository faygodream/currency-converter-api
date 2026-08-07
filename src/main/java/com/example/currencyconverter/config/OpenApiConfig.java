package com.example.currencyconverter.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI currencyConverterOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Currency Converter API")
                .version("1.0.0")
                .description("""
                        REST API for currency conversion.
                        Exchange rates are provided by the free Frankfurter API (https://api.frankfurter.app)
                        and cached in memory for one hour.""")
                .contact(new Contact().name("Currency Converter API"))
                .license(new License().name("MIT")));
    }
}
