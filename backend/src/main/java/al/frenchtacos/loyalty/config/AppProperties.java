package al.frenchtacos.loyalty.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(ZoneId zone, String publicUrl, boolean secureCookies, String mailFrom, Owner owner) {

    /** Pronari i parë; krijohet në nisje vetëm nëse databaza nuk ka ende pronar. */
    public record Owner(String name, String email, String password) {
    }
}
