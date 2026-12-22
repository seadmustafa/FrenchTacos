package al.frenchtacos.loyalty.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
class AppConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("French Tacos Loyalty API")
                        .version("1.0")
                        .description("""
                                Karta e besnikërisë: 9 porosi, e dhjeta falas.

                                Hyrja bëhet me cookie HttpOnly, një për çdo rol. Hyr nga vetë aplikacioni ose nga \
                                endpoint-et e hyrjes më poshtë dhe Swagger UI do ta përdorë cookie-n automatikisht. \
                                Gabimet kthehen si `application/problem+json` me një fushë `code`."""))
                .components(new Components()
                        .addSecuritySchemes("customer", cookie("ft_customer"))
                        .addSecuritySchemes("register", cookie("ft_register"))
                        .addSecuritySchemes("staff", cookie("ft_staff"))
                        .addSecuritySchemes("owner", cookie("ft_owner")));
    }

    private static SecurityScheme cookie(String name) {
        return new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name(name);
    }
}
