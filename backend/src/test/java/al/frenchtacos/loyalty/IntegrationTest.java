package al.frenchtacos.loyalty;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import al.frenchtacos.loyalty.common.RateLimiter;
import al.frenchtacos.loyalty.owner.Owner;
import al.frenchtacos.loyalty.owner.OwnerRepository;
import al.frenchtacos.loyalty.staff.Register;
import al.frenchtacos.loyalty.staff.RegisterRepository;
import al.frenchtacos.loyalty.staff.Staff;
import al.frenchtacos.loyalty.staff.StaffRepository;
import al.frenchtacos.loyalty.visit.Product;
import al.frenchtacos.loyalty.visit.ProductRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Aplikacioni i plotë mbi një PostgreSQL të vërtetë; vetëm ora dhe serveri i emailit janë nën kontrollin e testit. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(IntegrationTest.Config.class)
public abstract class IntegrationTest {

    protected static final String PIN = "2222";
    protected static final String OWNER_EMAIL = "pronari@example.com";
    protected static final String OWNER_PASSWORD = "fjalekalim-prove";

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected TestClock clock;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected StaffRepository staffRepository;
    @Autowired
    private RegisterRepository registers;
    @Autowired
    private OwnerRepository owners;
    @Autowired
    private ProductRepository products;
    @Autowired
    private PasswordEncoder encoder;
    @Autowired
    private RateLimiter limiter;
    @MockitoBean
    protected JavaMailSender mailSender;

    protected UUID productId;
    protected UUID staffId;

    @BeforeEach
    void resetState() {
        jdbc.execute("truncate access_log, visits, sessions, registers, staff, owners, login_codes, customers, products");
        limiter.reset();
        clock.set(Instant.parse("2026-12-20T12:42:00Z"));
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));

        productId = products.save(Product.builder().name("Tacos pule").active(true).sortOrder(1).build()).getId();
        staffId = staffRepository.save(Staff.builder().name("Klea").active(true).pinHash(encoder.encode(PIN)).build())
                .getId();
        Register register = new Register("Arka 1");
        register.offerPairing("PAIRCODE", clock.instant().plus(Duration.ofMinutes(15)));
        registers.save(register);
        owners.save(Owner.builder().name("Besnik").email(OWNER_EMAIL).passwordHash(encoder.encode(OWNER_PASSWORD))
                .build());
    }

    protected ResultActions call(HttpMethod method, String path, Cookie cookie, String json) throws Exception {
        // Njësoj si frontend-i: vlera e cookie-t XSRF-TOKEN kthehet në header.
        var builder = request(method, path).cookie(new Cookie("XSRF-TOKEN", "prove")).header("X-XSRF-TOKEN", "prove");
        if (cookie != null) {
            builder.cookie(cookie);
        }
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder);
    }

    protected ResultActions post(String path, Cookie cookie, String json) throws Exception {
        return call(HttpMethod.POST, path, cookie, json);
    }

    protected ResultActions get(String path, Cookie cookie) throws Exception {
        return call(HttpMethod.GET, path, cookie, null);
    }

    protected static <T> T read(ResultActions result, String jsonPath) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), jsonPath);
    }

    /** Kodi 6-shifror nis temën e emailit, prandaj testi e lexon ashtu siç do ta lexonte klienti. */
    protected String lastMailSubject() throws Exception {
        ArgumentCaptor<MimeMessage> mail = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, atLeastOnce()).send(mail.capture());
        return mail.getValue().getSubject();
    }

    protected String lastCode() throws Exception {
        return lastMailSubject().substring(0, 6);
    }

    protected static String registration(String name, String email) {
        return """
                {"name":"%s","email":"%s","ageConfirmed":true,"termsAccepted":true,"marketingOptIn":false,"language":"SQ"}
                """.formatted(name, email);
    }

    protected Cookie registerCustomer(String name, String email) throws Exception {
        String challenge = read(post("/api/auth/register", null, registration(name, email)), "$.challengeId");
        return verifyCode(challenge, lastCode());
    }

    protected Cookie verifyCode(String challenge, String code) throws Exception {
        return post("/api/auth/verify", null, "{\"challengeId\":\"%s\",\"code\":\"%s\"}".formatted(challenge, code))
                .andReturn().getResponse().getCookie("ft_customer");
    }

    protected Cookie pairRegister() throws Exception {
        return post("/api/register/pair", null, "{\"code\":\"paircode\"}").andReturn().getResponse()
                .getCookie("ft_register");
    }

    protected Cookie loginStaff() throws Exception {
        return pin(pairRegister(), PIN).andReturn().getResponse().getCookie("ft_staff");
    }

    protected ResultActions pin(Cookie register, String pin) throws Exception {
        return post("/api/register/login", register, "{\"staffId\":\"%s\",\"pin\":\"%s\"}".formatted(staffId, pin));
    }

    protected Cookie loginOwner() throws Exception {
        return post("/api/owner/login", null,
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(OWNER_EMAIL, OWNER_PASSWORD))
                .andReturn().getResponse().getCookie("ft_owner");
    }

    protected String order() {
        return order(UUID.randomUUID());
    }

    protected String order(UUID requestId) {
        return "{\"productId\":\"%s\",\"requestId\":\"%s\"}".formatted(productId, requestId);
    }

    protected UUID customerId(String email) {
        return jdbc.queryForObject("select id from customers where email = ?", UUID.class, email);
    }
}
