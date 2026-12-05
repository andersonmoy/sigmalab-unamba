package pe.edu.unamba.sigmalab;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IdentityIntegrationTest {
  static final EmbeddedPostgres pg;

  static {
    try {
      pg =
          EmbeddedPostgres.builder()
              .setServerConfig("unix_socket_directories", "")
              .setPort(0)
              .start();
    } catch (Exception e) {
      throw new ExceptionInInitializerError(e);
    }
  }

  @DynamicPropertySource
  static void config(DynamicPropertyRegistry p) {
    p.add("spring.datasource.url", () -> pg.getJdbcUrl("postgres", "postgres"));
    p.add("spring.datasource.username", () -> "postgres");
    p.add("spring.datasource.password", () -> "");
    p.add("sigmalab.bootstrap-password", () -> "Initial-test-2026!");
  }

  @Autowired MockMvc mvc;
  @Autowired Identity users;
  @Autowired JdbcTemplate db;
  @Autowired ObjectMapper json;
  static final String INITIAL = "Temporary-pass-2026!", FINAL = "Personal-pass-2026!";
  static AtomicInteger seq = new AtomicInteger();
  UUID lab;

  @BeforeAll
  void prepare() {
    users.changePassword("admin", "Initial-test-2026!", FINAL);
    lab = db.queryForObject("SELECT id FROM lab LIMIT 1", UUID.class);
  }

  @AfterAll
  void stop() throws Exception {
    pg.close();
  }

  Identity.Account account(String role, boolean ready) {
    String name = "test" + UUID.randomUUID().toString().substring(0, 8);
    var a =
        users.create(
            new Identity.Create(
                name,
                "Persona de prueba",
                INITIAL,
                List.of(new Identity.Grant(role, role.equals("ADMIN") ? null : lab))),
            "admin");
    if (ready) users.changePassword(name, INITIAL, FINAL);
    return users.byName(name);
  }

  MockHttpSession login(String name, String pass) throws Exception {
    return (MockHttpSession)
        mvc.perform(
                post("/api/v1/auth/login")
                    .with(csrf())
                    .with(
                        r -> {
                          r.setRemoteAddr("10.0.0." + seq.incrementAndGet());
                          return r;
                        })
                    .param("username", name)
                    .param("password", pass))
            .andExpect(status().isOk())
            .andReturn()
            .getRequest()
            .getSession(false);
  }

  @Test
  void anonymousCannotReadAccounts() throws Exception {
    mvc.perform(get("/api/v1/admin/users")).andExpect(status().isUnauthorized());
  }

  @Test
  void credentialsAreRequired() throws Exception {
    mvc.perform(
            post("/api/v1/auth/login")
                .with(csrf())
                .param("username", "admin")
                .param("password", "wrong"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void csrfRequiredForLogin() throws Exception {
    mvc.perform(post("/api/v1/auth/login").param("username", "admin").param("password", FINAL))
        .andExpect(status().isForbidden());
  }

  @Test
  void freshCsrfEndpointWorks() throws Exception {
    mvc.perform(get("/api/v1/auth/csrf"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty());
  }

  @Test
  void loginAndLogoutInvalidateSession() throws Exception {
    var s = login("admin", FINAL);
    mvc.perform(get("/api/v1/auth/me").session(s))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value("admin"));
    mvc.perform(post("/api/v1/auth/logout").session(s).with(csrf()))
        .andExpect(status().isNoContent());
    assertTrue(s.isInvalid());
  }

  @Test
  void initialPasswordMustChangeBeforeWorking() throws Exception {
    var a = account("ESTUDIANTE", false);
    var s = login(a.username(), INITIAL);
    mvc.perform(get("/api/v1/laboratories").session(s)).andExpect(status().is(428));
    mvc.perform(
            post("/api/v1/auth/change-password")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(
                    json.writeValueAsString(
                        Map.of("currentPassword", INITIAL, "newPassword", FINAL))))
        .andExpect(status().isNoContent());
    assertTrue(s.isInvalid());
    assertFalse(users.byName(a.username()).mustChange());
  }

  @Test
  void studentCannotManageUsers() throws Exception {
    var a = account("ESTUDIANTE", true);
    var s = login(a.username(), FINAL);
    mvc.perform(get("/api/v1/admin/users").session(s)).andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/admin/audit").session(s)).andExpect(status().isForbidden());
  }

  @Test
  void administratorCreatesAccountWithoutLeakingHash() throws Exception {
    var s = login("admin", FINAL);
    var c =
        new Identity.Create(
            "new" + UUID.randomUUID().toString().substring(0, 8),
            "Nuevo usuario",
            INITIAL,
            List.of(new Identity.Grant("DOCENTE", lab)));
    mvc.perform(
            post("/api/v1/admin/users")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(c)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.mustChange").value(true))
        .andExpect(jsonPath("$.password_hash").doesNotExist())
        .andExpect(jsonPath("$.password").doesNotExist());
    String hash =
        db.queryForObject(
            "SELECT password_hash FROM app_user WHERE username=?", String.class, c.username());
    assertNotEquals(INITIAL, hash);
    assertTrue(hash.startsWith("$2"));
  }

  @Test
  void duplicateUserAndBadGrantRejected() {
    var a = account("DOCENTE", true);
    assertThrows(
        Exception.class,
        () ->
            users.create(
                new Identity.Create(a.username(), "Duplicado", INITIAL, a.grants()), "admin"));
    assertThrows(
        Exception.class,
        () ->
            users.create(
                new Identity.Create(
                    "invalid", "Invalido", INITIAL, List.of(new Identity.Grant("ADMIN", lab))),
                "admin"));
  }

  @Test
  void csrfRequiredForAdminMutation() throws Exception {
    var s = login("admin", FINAL);
    mvc.perform(
            post("/api/v1/admin/users").session(s).contentType("application/json").content("{}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void deactivationRevokesExistingSession() throws Exception {
    var a = account("TECNICO", true);
    var s = login(a.username(), FINAL);
    users.update(a.id(), new Identity.Update(a.name(), false, a.version(), a.grants()), "admin");
    mvc.perform(get("/api/v1/auth/me").session(s)).andExpect(status().isUnauthorized());
  }

  @Test
  void roleChangeRevokesExistingSession() throws Exception {
    var a = account("DOCENTE", true);
    var s = login(a.username(), FINAL);
    users.update(
        a.id(),
        new Identity.Update(
            a.name(), true, a.version(), List.of(new Identity.Grant("ESTUDIANTE", lab))),
        "admin");
    mvc.perform(get("/api/v1/auth/me").session(s)).andExpect(status().isUnauthorized());
  }

  @Test
  void lastAdminCannotLoseAccess() {
    var a = users.byName("admin");
    assertThrows(
        Exception.class,
        () ->
            users.update(
                a.id(), new Identity.Update(a.name(), false, a.version(), a.grants()), "admin"));
    assertThrows(
        Exception.class,
        () ->
            users.update(
                a.id(),
                new Identity.Update(
                    a.name(), true, a.version(), List.of(new Identity.Grant("DOCENTE", lab))),
                "admin"));
    assertTrue(users.byName("admin").active());
  }

  @Test
  void staleEditRejected() {
    var a = account("ESTUDIANTE", true);
    users.update(a.id(), new Identity.Update("Cambio", true, a.version(), a.grants()), "admin");
    assertThrows(
        Exception.class,
        () ->
            users.update(
                a.id(), new Identity.Update("Viejo", true, a.version(), a.grants()), "admin"));
    assertEquals("Cambio", users.byId(a.id()).name());
  }

  @Test
  void recoveryWorksOnceAndRevokesSessions() throws Exception {
    var a = account("ESTUDIANTE", true);
    var s = login(a.username(), FINAL);
    String token = (String) users.reset(a.id(), "admin").get("code");
    mvc.perform(get("/api/v1/auth/me").session(s)).andExpect(status().isUnauthorized());
    mvc.perform(
            post("/api/v1/auth/redeem-reset")
                .with(csrf())
                .contentType("application/json")
                .content(
                    json.writeValueAsString(
                        Map.of("code", token, "newPassword", "Recovered-pass-2026!"))))
        .andExpect(status().isNoContent());
    assertThrows(Exception.class, () -> users.redeem(token, FINAL));
    assertNotNull(login(a.username(), "Recovered-pass-2026!"));
  }

  @Test
  void expiredRecoveryAndOldRecoveryRejected() {
    var a = account("ESTUDIANTE", true);
    String first = (String) users.reset(a.id(), "admin").get("code");
    String second = (String) users.reset(a.id(), "admin").get("code");
    assertThrows(Exception.class, () -> users.redeem(first, FINAL));
    db.update(
        "UPDATE reset_token SET expires_at=now()-interval '1 hour' WHERE token_hash=?",
        Identity.digest(second));
    assertThrows(Exception.class, () -> users.redeem(second, FINAL));
  }

  @Test
  void labScopeDoesNotExposeOtherLabs() throws Exception {
    UUID other = UUID.randomUUID();
    db.update(
        "INSERT INTO lab(id,code,name) VALUES (?,?,?)",
        other,
        "OTRO-" + other.toString().substring(0, 6),
        "Otro laboratorio");
    var a = account("ESTUDIANTE", true);
    mvc.perform(get("/api/v1/laboratories").session(login(a.username(), FINAL)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(lab.toString()));
  }

  @Test
  void auditCannotBeChangedAndContainsNoSecrets() {
    users.audit("test", "TEST", "record", "safe");
    assertThrows(
        Exception.class,
        () -> db.update("UPDATE audit_event SET detail='changed' WHERE actor='test'"));
    String detail =
        String.join(" ", db.queryForList("SELECT detail FROM audit_event", String.class));
    assertFalse(detail.contains(INITIAL));
    assertFalse(detail.contains(FINAL));
  }

  @Test
  void passwordRejectsShortOrSameAndRecordsRemain() {
    var a = account("ESTUDIANTE", true);
    assertThrows(Exception.class, () -> users.changePassword(a.username(), FINAL, "short"));
    assertThrows(Exception.class, () -> users.changePassword(a.username(), FINAL, FINAL));
    assertNotNull(users.byId(a.id()));
  }

  @Test
  void loginRateIsBounded() throws Exception {
    for (int i = 0; i < 20; i++)
      mvc.perform(
              post("/api/v1/auth/login")
                  .with(csrf())
                  .with(
                      r -> {
                        r.setRemoteAddr("192.0.2.55");
                        return r;
                      })
                  .param("username", "missing")
                  .param("password", "x"))
          .andExpect(status().isUnauthorized());
    mvc.perform(
            post("/api/v1/auth/login")
                .with(csrf())
                .with(
                    r -> {
                      r.setRemoteAddr("192.0.2.55");
                      return r;
                    })
                .param("username", "missing")
                .param("password", "x"))
        .andExpect(status().isTooManyRequests());
  }
}
