package al.frenchtacos.loyalty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StaffFlowTest extends IntegrationTest {

    private Cookie customer;
    private Cookie klea;
    private UUID artaId;

    @BeforeEach
    void setUp() throws Exception {
        customer = registerCustomer("Arta", "arta@example.com");
        artaId = customerId("arta@example.com");
        klea = loginStaff();
    }

    private String stamps() {
        return "/api/staff/cards/" + artaId + "/stamps";
    }

    private String rewards() {
        return "/api/staff/cards/" + artaId + "/rewards";
    }

    private void fillCard() throws Exception {
        for (int i = 1; i <= 9; i++) {
            clock.advance(Duration.ofMinutes(1));
            post(stamps(), klea, order()).andExpect(jsonPath("$.stamps").value(i));
        }
    }

    @Test
    void ninePaidOrdersMakeTheTenthFree() throws Exception {
        post(rewards(), klea, order()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("REWARD_NOT_READY"));
        fillCard();
        get("/api/customer/card", customer).andExpect(jsonPath("$.rewardReady").value(true));

        clock.advance(Duration.ofMinutes(1));
        post(rewards(), klea, order())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("REWARD"))
                .andExpect(jsonPath("$.stamps").value(0));
        get("/api/customer/visits", customer)
                .andExpect(jsonPath("$.visits.length()").value(10))
                .andExpect(jsonPath("$.visits[0].kind").value("REWARD"))
                .andExpect(jsonPath("$.visits[1].stampNumber").value(9));
        get("/api/staff/me", klea)
                .andExpect(jsonPath("$.stampsToday").value(9))
                .andExpect(jsonPath("$.rewardsToday").value(1));
    }

    @Test
    void customerCanKeepTheRewardForAnotherDay() throws Exception {
        fillCard();
        clock.advance(Duration.ofMinutes(1));
        post(stamps(), klea, order())
                .andExpect(jsonPath("$.kind").value("PAID"))
                .andExpect(jsonPath("$.stamps").value(9));
        post(rewards(), klea, order()).andExpect(status().isOk());
    }

    @Test
    void retryWithTheSameRequestIdAddsOneStamp() throws Exception {
        String body = order(UUID.randomUUID());
        String first = read(post(stamps(), klea, body), "$.visitId");
        String second = read(post(stamps(), klea, body).andExpect(jsonPath("$.stamps").value(1)), "$.visitId");
        assertThat(second).isEqualTo(first);
    }

    @Test
    void parallelOrdersNeverOverfillOrLoseStamps() throws Exception {
        List<Callable<Integer>> orders = IntStream.range(0, 12)
                .<Callable<Integer>>mapToObj(i -> () -> post(stamps(), klea, order()).andReturn().getResponse().getStatus())
                .toList();
        try (var pool = Executors.newFixedThreadPool(6)) {
            for (var result : pool.invokeAll(orders)) {
                assertThat(result.get()).isEqualTo(200);
            }
        }
        assertThat(jdbc.queryForObject("select stamps from customers where id = ?", Integer.class, artaId)).isEqualTo(9);
        assertThat(jdbc.queryForList("select stamp_number from visits where kind = 'STAMP' order by 1", Integer.class))
                .containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);
        assertThat(jdbc.queryForObject("select count(*) from visits where kind = 'PAID'", Integer.class)).isEqualTo(3);
    }

    @Test
    void undoWorksForTwoMinutesAndOnlyOnce() throws Exception {
        String visit = read(post(stamps(), klea, order()), "$.visitId");
        clock.advance(Duration.ofSeconds(119));
        post("/api/staff/visits/" + visit + "/undo", klea, null).andExpect(jsonPath("$.stamps").value(0));
        post("/api/staff/visits/" + visit + "/undo", klea, null).andExpect(status().isConflict());

        String late = read(post(stamps(), klea, order()), "$.visitId");
        clock.advance(Duration.ofSeconds(121));
        post("/api/staff/visits/" + late + "/undo", klea, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("UNDO_EXPIRED"));
    }

    @Test
    void undoingARewardGivesItBack() throws Exception {
        fillCard();
        clock.advance(Duration.ofMinutes(1));
        String visit = read(post(rewards(), klea, order()), "$.visitId");
        post("/api/staff/visits/" + visit + "/undo", klea, null).andExpect(jsonPath("$.stamps").value(9));
    }

    @Test
    void cardIsFoundByQrCodeAndEmail() throws Exception {
        String qr = read(get("/api/customer/card", customer), "$.qrPayload");
        String code = read(get("/api/customer/card", customer), "$.cardCode");
        for (String query : List.of(qr, code, code.toLowerCase(), code.substring(3), "ARTA@example.com")) {
            post("/api/staff/cards/lookup", klea, "{\"query\":\"%s\"}".formatted(query))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Arta"));
        }
        post("/api/staff/cards/lookup", klea, "{\"query\":\"FT-0000\"}").andExpect(status().isNotFound());
    }

    @Test
    void wrongPinLocksTheNameForFiveMinutes() throws Exception {
        clock.advance(Duration.ofMinutes(1));
        jdbc.update("delete from sessions");
        Cookie register = repairedRegister();
        for (int i = 0; i < 5; i++) {
            pin(register, "9999").andExpect(status().isBadRequest());
        }
        pin(register, PIN).andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("PIN_LOCKED"));
        clock.advance(Duration.ofMinutes(5));
        pin(register, PIN).andExpect(status().isNoContent());
    }

    @Test
    void staffLoginNeedsAPairedPhone() throws Exception {
        get("/api/register/roster", null).andExpect(status().isUnauthorized());
        pin(null, PIN).andExpect(status().isUnauthorized());
        post("/api/register/pair", null, "{\"code\":\"PAIRCODE\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PAIRING_INVALID"));
    }

    private Cookie repairedRegister() throws Exception {
        Cookie owner = loginOwner();
        String registerId = read(get("/api/owner/registers", owner), "$[0].id");
        String code = read(post("/api/owner/registers/" + registerId + "/pairing", owner, null), "$.code");
        return post("/api/register/pair", null, "{\"code\":\"%s\"}".formatted(code)).andReturn().getResponse()
                .getCookie("ft_register");
    }
}
