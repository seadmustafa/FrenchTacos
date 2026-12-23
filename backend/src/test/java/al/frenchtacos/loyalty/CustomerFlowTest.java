package al.frenchtacos.loyalty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class CustomerFlowTest extends IntegrationTest {

    @Test
    void registrationCreatesTheCardOnlyAfterTheEmailCode() throws Exception {
        String challenge = read(post("/api/auth/register", null, registration("Arta", "Arta@Example.com"))
                .andExpect(status().isOk()), "$.challengeId");
        assertThat(jdbc.queryForObject("select count(*) from customers", Integer.class)).isZero();

        Cookie card = verifyCode(challenge, lastCode());

        assertThat(card.isHttpOnly()).isTrue();
        assertThat(card.getSecure()).isTrue();
        get("/api/customer/card", card)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Arta"))
                .andExpect(jsonPath("$.stamps").value(0))
                .andExpect(jsonPath("$.rewardReady").value(false))
                .andExpect(jsonPath("$.cardCode").value(matchesPattern("FT-[2-9A-Z]{4}")))
                .andExpect(jsonPath("$.qrPayload").value(startsWith("FT:")));
    }

    @Test
    void ageAndTermsAreRequired() throws Exception {
        post("/api/auth/register", null, registration("Arta", "arta@example.com").replace("true", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"))
                .andExpect(jsonPath("$.fields").value(hasItems("ageConfirmed", "termsAccepted")));
    }

    @Test
    void codeIsClosedAfterFiveWrongAttempts() throws Exception {
        String challenge = read(post("/api/auth/register", null, registration("Arta", "arta@example.com")), "$.challengeId");
        String code = lastCode();
        String wrong = code.equals("000000") ? "000001" : "000000";
        String body = "{\"challengeId\":\"%s\",\"code\":\"%s\"}";
        for (int i = 0; i < 4; i++) {
            post("/api/auth/verify", null, body.formatted(challenge, wrong))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("CODE_WRONG"));
        }
        post("/api/auth/verify", null, body.formatted(challenge, wrong)).andExpect(jsonPath("$.code").value("CODE_EXPIRED"));
        post("/api/auth/verify", null, body.formatted(challenge, code)).andExpect(jsonPath("$.code").value("CODE_EXPIRED"));
    }

    @Test
    void codeExpiresAfterTenMinutesAndWorksOnce() throws Exception {
        String challenge = read(post("/api/auth/register", null, registration("Arta", "arta@example.com")), "$.challengeId");
        String first = lastCode();
        clock.advance(Duration.ofMinutes(10));
        assertThat(verifyCode(challenge, first)).isNull();

        String resent = read(post("/api/auth/resend", null, "{\"challengeId\":\"%s\"}".formatted(challenge)), "$.challengeId");
        String second = lastCode();
        assertThat(verifyCode(resent, second)).isNotNull();
        assertThat(verifyCode(resent, second)).isNull();
    }

    @Test
    void resendWaitsForTheCooldown() throws Exception {
        String challenge = read(post("/api/auth/register", null, registration("Arta", "arta@example.com")), "$.challengeId");
        String body = "{\"challengeId\":\"%s\"}".formatted(challenge);
        post("/api/auth/resend", null, body)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("CODE_COOLDOWN"));
        clock.advance(Duration.ofSeconds(61));
        post("/api/auth/resend", null, body).andExpect(status().isOk());
    }

    @Test
    void loginDoesNotRevealWhetherAnEmailHasACard() throws Exception {
        post("/api/auth/login", null, "{\"email\":\"askush@example.com\",\"language\":\"EN\"}").andExpect(status().isOk());
        assertThat(lastMailSubject()).isEqualTo("This email has no French Tacos card yet");
    }

    @Test
    void registrationRightAfterALoginWithoutACardIsNotBlocked() throws Exception {
        post("/api/auth/login", null, "{\"email\":\"arta@example.com\",\"language\":\"SQ\"}").andExpect(status().isOk());
        String body = registration("Arta", "arta@example.com");
        String challenge = read(post("/api/auth/register", null, body).andExpect(status().isOk()), "$.challengeId");
        String code = lastCode();
        post("/api/auth/register", null, body)
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("CODE_COOLDOWN"));
        assertThat(verifyCode(challenge, code)).isNotNull();
    }

    @Test
    void existingCustomerSignsInAgainWithoutANewCard() throws Exception {
        registerCustomer("Arta", "arta@example.com");
        clock.advance(Duration.ofMinutes(2));
        String challenge = read(post("/api/auth/login", null, "{\"email\":\"arta@example.com\",\"language\":\"SQ\"}"), "$.challengeId");
        assertThat(verifyCode(challenge, lastCode())).isNotNull();
        assertThat(jdbc.queryForObject("select count(*) from customers", Integer.class)).isEqualTo(1);
    }

    @Test
    void failedMailCanBeRetriedImmediately() throws Exception {
        doThrow(new MailSendException("smtp")).doNothing().when(mailSender).send(any(MimeMessage.class));
        String body = registration("Arta", "arta@example.com");
        post("/api/auth/register", null, body)
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("MAIL_FAILED"));
        post("/api/auth/register", null, body).andExpect(status().isOk());
    }

    @Test
    void customerEditsAndExportsTheirData() throws Exception {
        Cookie card = registerCustomer("Arta", "arta@example.com");
        call(HttpMethod.PATCH, "/api/customer/profile", card, "{\"name\":\" Arta B. \",\"marketingOptIn\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Arta B."))
                .andExpect(jsonPath("$.marketingOptIn").value(true))
                .andExpect(jsonPath("$.language").value("SQ"));
        call(HttpMethod.PATCH, "/api/customer/profile", card, "{\"name\":\"  \"}").andExpect(status().isBadRequest());
        get("/api/customer/export", card)
                .andExpect(header().string("Content-Disposition", startsWith("attachment")))
                .andExpect(jsonPath("$.profile.email").value("arta@example.com"));
    }

    @Test
    void deletionClosesTheCardAtOnceAndAllowsAFreshStart() throws Exception {
        Cookie card = registerCustomer("Arta", "arta@example.com");
        call(HttpMethod.DELETE, "/api/customer/account", card, null).andExpect(status().isNoContent());
        get("/api/customer/card", card).andExpect(status().isUnauthorized());

        clock.advance(Duration.ofMinutes(2));
        Cookie fresh = registerCustomer("Arta", "arta@example.com");
        get("/api/customer/card", fresh).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from customers where erased_at is not null and name is null", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void requestsWithoutCsrfTokenAreRejected() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"arta@example.com\",\"language\":\"SQ\"}")).andExpect(status().isForbidden());
    }
}
