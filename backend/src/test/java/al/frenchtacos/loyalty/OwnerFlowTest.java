package al.frenchtacos.loyalty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import al.frenchtacos.loyalty.privacy.RetentionJob;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

class OwnerFlowTest extends IntegrationTest {

    @Autowired
    private RetentionJob retention;

    private Cookie customer;
    private Cookie staff;
    private Cookie owner;
    private UUID artaId;

    @BeforeEach
    void setUp() throws Exception {
        customer = registerCustomer("Arta", "arta@example.com");
        artaId = customerId("arta@example.com");
        staff = loginStaff();
        owner = loginOwner();
    }

    private void visit() throws Exception {
        post("/api/staff/cards/" + artaId + "/stamps", staff, order()).andExpect(status().isOk());
    }

    @Test
    void rolesCannotReachEachOthersEndpoints() throws Exception {
        for (Cookie cookie : new Cookie[]{null, customer, staff}) {
            get("/api/owner/customers", cookie).andExpect(status().isUnauthorized());
        }
        // Edhe një token i vlefshëm klienti, i vendosur në cookie-n e pronarit, nuk pranohet.
        get("/api/owner/customers", new Cookie("ft_owner", customer.getValue())).andExpect(status().isUnauthorized());
        get("/api/staff/me", new Cookie("ft_staff", customer.getValue())).andExpect(status().isUnauthorized());
        get("/api/customer/card", new Cookie("ft_customer", staff.getValue())).andExpect(status().isUnauthorized());
    }

    @Test
    void dashboardCountsVisitsInTheLocalTimeZone() throws Exception {
        visit();
        clock.advance(Duration.ofHours(10).plusMinutes(30));
        visit(); // 23:12 UTC është tashmë dita tjetër në Tiranë
        get("/api/owner/dashboard?days=7", loginOwner())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.to").value("2026-12-21"))
                .andExpect(jsonPath("$.daily.length()").value(7))
                .andExpect(jsonPath("$.daily[5].visits").value(1))
                .andExpect(jsonPath("$.daily[6].visits").value(1))
                .andExpect(jsonPath("$.totals.visits").value(2))
                .andExpect(jsonPath("$.totals.returningCustomers").value(1))
                .andExpect(jsonPath("$.totals.newCustomers").value(1))
                .andExpect(jsonPath("$.topProducts[0].name").value("Tacos pule"));
        get("/api/owner/dashboard?days=0", loginOwner()).andExpect(status().isBadRequest());
    }

    @Test
    void customerListHidesEmailsAndOpeningOneIsLogged() throws Exception {
        visit();
        get("/api/owner/customers?q=art", owner)
                .andExpect(jsonPath("$.matching").value(1))
                .andExpect(jsonPath("$.items[0].email").value("a•••@example.com"))
                .andExpect(jsonPath("$.items[0].visits").value(1));
        get("/api/owner/customers?q=%25", owner).andExpect(jsonPath("$.matching").value(0));

        get("/api/owner/customers/" + artaId, owner).andExpect(jsonPath("$.email").value("arta@example.com"));
        get("/api/owner/access-log", owner)
                .andExpect(jsonPath("$[0].actor").value("Besnik"))
                .andExpect(jsonPath("$[0].action").value("VIEWED_CUSTOMER"))
                .andExpect(jsonPath("$[0].customerName").value("Arta"));
    }

    @Test
    void exportKeepsEmailsHiddenWithoutConsentAndDefusesFormulas() throws Exception {
        call(HttpMethod.PATCH, "/api/customer/profile", customer, "{\"name\":\"=1+1\"}");
        String csv = get("/api/owner/customers.csv", owner).andReturn().getResponse().getContentAsString();
        assertThat(csv).contains("\"'=1+1\"").contains("a•••@example.com").doesNotContain("arta@example.com");
        get("/api/owner/access-log", owner).andExpect(jsonPath("$[0].action").value("EXPORTED_CUSTOMERS"));
    }

    @Test
    void ownerCompletesADeletionRequestAndVisitsStayAnonymous() throws Exception {
        visit();
        post("/api/owner/deletion-requests/" + artaId + "/complete", owner, null).andExpect(status().isNotFound());
        call(HttpMethod.DELETE, "/api/customer/account", customer, null);
        get("/api/owner/deletion-requests", owner)
                .andExpect(jsonPath("$[0].name").value("Arta"))
                .andExpect(jsonPath("$[0].deadline").value("2027-01-19T12:42:00Z"));

        post("/api/owner/deletion-requests/" + artaId + "/complete", owner, null).andExpect(status().isNoContent());

        get("/api/owner/deletion-requests", owner).andExpect(jsonPath("$.length()").value(0));
        get("/api/owner/visits/recent", owner)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customerName").isEmpty());
        assertThat(jdbc.queryForObject("select count(*) from login_codes", Integer.class)).isZero();
    }

    @Test
    void nightlyJobErasesOverdueRequestsBeforeTheDeadline() throws Exception {
        call(HttpMethod.DELETE, "/api/customer/account", customer, null);
        clock.advance(Duration.ofDays(28));
        retention.run();
        assertThat(erasedCount()).isZero();
        clock.advance(Duration.ofDays(1));
        retention.run();
        assertThat(erasedCount()).isEqualTo(1);
    }

    @Test
    void nightlyJobRemovesDataOlderThanTwentyFourMonths() throws Exception {
        visit();
        clock.advance(Duration.ofDays(700));
        retention.run();
        assertThat(erasedCount()).isZero();
        clock.advance(Duration.ofDays(40));
        retention.run();
        assertThat(erasedCount()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from visits", Integer.class)).isZero();
    }

    @Test
    void ownerManagesProductsAndDuplicatesAreRejected() throws Exception {
        String body = "{\"name\":\"Tacos i ri\",\"active\":true,\"sortOrder\":5}";
        String id = read(post("/api/owner/products", owner, body).andExpect(status().isCreated()), "$.id");
        post("/api/owner/products", owner, body).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFLICT"));
        call(HttpMethod.PUT, "/api/owner/products/" + id, owner, body.replace("true", "false")).andExpect(status().isOk());
        get("/api/staff/products", staff).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void deactivatingStaffEndsTheirSession() throws Exception {
        get("/api/staff/me", staff).andExpect(status().isOk());
        call(HttpMethod.PUT, "/api/owner/staff/" + staffId, owner, "{\"name\":\"Klea\",\"active\":false}")
                .andExpect(status().isOk());
        get("/api/staff/me", staff).andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocumentListsEveryArea() throws Exception {
        get("/v3/api-docs", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/verify']").exists())
                .andExpect(jsonPath("$.paths['/api/staff/cards/{customerId}/stamps']").exists())
                .andExpect(jsonPath("$.paths['/api/owner/dashboard']").exists());
    }

    private Integer erasedCount() {
        return jdbc.queryForObject("select count(*) from customers where erased_at is not null", Integer.class);
    }
}
