package al.frenchtacos.loyalty;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** Faqja kur e shërben vetë aplikacioni, pa nginx (instalimi në Windows). */
@TestPropertySource(properties = {"app.web-root=src/test/resources/web", "spring.web.resources.add-mappings=false"})
class WebAppTest extends IntegrationTest {

    @Test
    void everyPageOpensTheAppWithSecurityHeaders() throws Exception {
        for (String path : new String[]{"/", "/stafi", "/paneli/klientet"}) {
            get(path, null)
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("french-tacos-test")))
                    .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                    .andExpect(header().string("X-Frame-Options", "DENY"))
                    .andExpect(header().string("Cache-Control", "no-cache"));
        }
    }

    @Test
    void apiStaysClosedAndMissingAssetsAreNotFound() throws Exception {
        get("/api/owner/me", null).andExpect(status().isUnauthorized());
        get("/actuator/env", null).andExpect(status().isUnauthorized());
        get("/assets/mungon.js", null).andExpect(status().isNotFound());
    }
}
