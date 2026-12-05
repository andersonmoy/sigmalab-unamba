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
class InventoryIntegrationTest {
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

  Map<String, Object> data(UUID labId) {
    var x = new LinkedHashMap<String, Object>();
    x.put("labId", labId);
    x.put("name", "Equipo de prueba");
    x.put("category", "COMPUTADORA");
    x.put("brand", "Marca");
    x.put("model", "Modelo");
    x.put("serial", "");
    x.put("patrimonial", "");
    x.put("position", "Fila A · Puesto 01");
    x.put("notes", "");
    x.put("status", "OPERATIVO");
    x.put("version", 0);
    x.put("reason", "Registro de prueba");
    return x;
  }

  String create(MockHttpSession s, Map<String, Object> x) throws Exception {
    return mvc.perform(
            post("/api/v1/inventory")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isCreated())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  String id(String body) throws Exception {
    return json.readTree(body).get("id").asText();
  }

  @Test
  void anonymousAndCsrfEnforced() throws Exception {
    mvc.perform(get("/api/v1/inventory")).andExpect(status().isUnauthorized());
    mvc.perform(
            post("/api/v1/inventory")
                .session(login("admin", FINAL))
                .contentType("application/json")
                .content(json.writeValueAsString(data(lab))))
        .andExpect(status().isForbidden());
  }

  @Test
  void createsPersistentEquipmentAndHistory() throws Exception {
    var s = login("admin", FINAL);
    String id = id(create(s, data(lab)));
    mvc.perform(get("/api/v1/inventory/" + id).session(s))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Equipo de prueba"));
    mvc.perform(get("/api/v1/inventory/" + id + "/history").session(s))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.items[0].actor").value("admin"));
    assertEquals(
        1,
        db.queryForObject(
            "SELECT count(*) FROM equipment WHERE id=?", Integer.class, UUID.fromString(id)));
  }

  @Test
  void viewerCannotCreateOrEdit() throws Exception {
    var a = account("DOCENTE", true);
    var s = login(a.username(), FINAL);
    mvc.perform(
            post("/api/v1/inventory")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(data(lab))))
        .andExpect(status().isForbidden());
    String id = id(create(login("admin", FINAL), data(lab)));
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(data(lab))))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/inventory/" + id).session(s)).andExpect(status().isOk());
  }

  @Test
  void technicianCanManageAssignedLab() throws Exception {
    var a = account("TECNICO", true);
    var s = login(a.username(), FINAL);
    var x = data(lab);
    String id = id(create(s, x));
    x.put("status", "AVERIADO");
    x.put("reason", "No enciende al conectar");
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));
  }

  @Test
  void otherLabHiddenFromListDetailAndHistory() throws Exception {
    UUID other = UUID.randomUUID();
    db.update(
        "INSERT INTO lab(id,code,name) VALUES (?,?,?)",
        other,
        "LAB-" + other.toString().substring(0, 8),
        "Otro laboratorio");
    var s = login("admin", FINAL);
    String body = create(s, data(other));
    String id = id(body), code = json.readTree(body).get("code").asText();
    var a = account("TECNICO", true);
    var limited = login(a.username(), FINAL);
    mvc.perform(get("/api/v1/inventory").param("q", code).session(limited))
        .andExpect(jsonPath("$.total").value(0));
    mvc.perform(get("/api/v1/inventory/" + id).session(limited)).andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/inventory/" + id + "/history").session(limited))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/inventory").param("labId", other.toString()).session(limited))
        .andExpect(status().isForbidden());
  }

  @Test
  void duplicatePatrimonialRejectedWithoutPartialWrite() throws Exception {
    var s = login("admin", FINAL);
    var x = data(lab);
    x.put("patrimonial", "PAT-" + UUID.randomUUID());
    create(s, x);
    mvc.perform(
            post("/api/v1/inventory")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isConflict());
    assertEquals(
        1,
        db.queryForObject(
            "SELECT count(*) FROM equipment WHERE patrimonial=?",
            Integer.class,
            x.get("patrimonial")));
  }

  @Test
  void staleUpdateRejectedAndHistoryUnchanged() throws Exception {
    var s = login("admin", FINAL);
    var x = data(lab);
    String id = id(create(s, x));
    x.put("name", "Actualizado");
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isOk());
    x.put("name", "Edicion obsoleta");
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isConflict());
    mvc.perform(get("/api/v1/inventory/" + id + "/history").session(s))
        .andExpect(jsonPath("$.total").value(2));
  }

  @Test
  void retiredEquipmentCannotReactivate() throws Exception {
    var s = login("admin", FINAL);
    var x = data(lab);
    x.put("status", "BAJA");
    String id = id(create(s, x));
    x.put("status", "OPERATIVO");
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isConflict());
  }

  @Test
  void invalidCategoryAndReasonRejected() throws Exception {
    var s = login("admin", FINAL);
    var x = data(lab);
    x.put("category", "INVENTADA");
    mvc.perform(
            post("/api/v1/inventory")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isBadRequest());
    x.put("category", "RED");
    x.put("reason", "        ");
    mvc.perform(
            post("/api/v1/inventory")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void historyImmutableAtDatabaseLevel() throws Exception {
    String id = id(create(login("admin", FINAL), data(lab)));
    assertThrows(
        org.springframework.dao.DataAccessException.class,
        () -> db.update("DELETE FROM equipment_history WHERE equipment_id=?", UUID.fromString(id)));
  }

  @Test
  void adminCreatesLabAndCannotDeactivateWithEquipment() throws Exception {
    var s = login("admin", FINAL);
    var x =
        new LinkedHashMap<String, Object>(
            Map.of(
                "code",
                "N-" + UUID.randomUUID().toString().substring(0, 8),
                "name",
                "Laboratorio nuevo",
                "location",
                "Pabellon A",
                "capacity",
                25,
                "active",
                true,
                "version",
                0));
    String body =
        mvc.perform(
                post("/api/v1/laboratories")
                    .session(s)
                    .with(csrf())
                    .contentType("application/json")
                    .content(json.writeValueAsString(x)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String id = id(body);
    create(s, data(UUID.fromString(id)));
    x.put("active", false);
    mvc.perform(
            put("/api/v1/laboratories/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isConflict());
  }

  @Test
  void inactiveLabRejectsNewEquipment() throws Exception {
    UUID other = UUID.randomUUID();
    db.update(
        "INSERT INTO lab(id,code,name,active) VALUES (?,?,?,false)",
        other,
        "I-" + other.toString().substring(0, 8),
        "Inactivo");
    var s = login("admin", FINAL);
    mvc.perform(
            post("/api/v1/inventory")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(data(other))))
        .andExpect(status().isConflict());
  }

  @Test
  void technicianCannotCreateLab() throws Exception {
    var a = account("TECNICO", true);
    var s = login(a.username(), FINAL);
    mvc.perform(
            post("/api/v1/laboratories")
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(
                    json.writeValueAsString(
                        Map.of(
                            "code",
                            "LAB-X",
                            "name",
                            "Laboratorio",
                            "location",
                            "",
                            "capacity",
                            0,
                            "active",
                            true,
                            "version",
                            0))))
        .andExpect(status().isForbidden());
  }

  @Test
  void paginationAndSummaryMatchStoredData() throws Exception {
    var s = login("admin", FINAL);
    String tag = "batch-" + UUID.randomUUID();
    for (int i = 0; i < 26; i++) {
      var x = data(lab);
      x.put("name", tag);
      create(s, x);
    }
    mvc.perform(get("/api/v1/inventory").param("q", tag).param("page", "0").session(s))
        .andExpect(jsonPath("$.total").value(26))
        .andExpect(jsonPath("$.items.length()").value(25));
    mvc.perform(get("/api/v1/inventory").param("q", tag).param("page", "1").session(s))
        .andExpect(jsonPath("$.items.length()").value(1));
    mvc.perform(get("/api/v1/inventory/summary").session(s))
        .andExpect(
            jsonPath("$.total")
                .value(db.queryForObject("SELECT count(*) FROM equipment", Integer.class)));
  }

  @Test
  void transferRequiresAdminEvenWithTwoLabGrants() throws Exception {
    UUID other = UUID.randomUUID();
    db.update(
        "INSERT INTO lab(id,code,name) VALUES (?,?,?)",
        other,
        "T-" + other.toString().substring(0, 8),
        "Destino");
    var a = account("TECNICO", true);
    db.update("INSERT INTO role_grant(user_id,role,lab_id) VALUES (?,'TECNICO',?)", a.id(), other);
    var s = login(a.username(), FINAL);
    var x = data(lab);
    String id = id(create(s, x));
    x.put("labId", other);
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(s)
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isForbidden());
    mvc.perform(
            put("/api/v1/inventory/" + id)
                .session(login("admin", FINAL))
                .with(csrf())
                .contentType("application/json")
                .content(json.writeValueAsString(x)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.labId").value(other.toString()));
  }

  @Test
  void upgradePreservesExistingAccountsAndLaboratories() throws Exception {
    String database = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
    db.execute("CREATE DATABASE " + database);
    String url = pg.getJdbcUrl("postgres", database);
    var old =
        new JdbcTemplate(
            new org.springframework.jdbc.datasource.DriverManagerDataSource(url, "postgres", ""));
    org.flywaydb.core.Flyway.configure()
        .dataSource(url, "postgres", "")
        .target("1")
        .load()
        .migrate();
    UUID l = UUID.randomUUID(), u = UUID.randomUUID();
    old.update(
        "INSERT INTO lab(id,code,name) VALUES (?,?,?)", l, "EXISTENTE", "Laboratorio existente");
    old.update(
        "INSERT INTO app_user(id,username,display_name,password_hash,version,must_change) VALUES"
            + " (?,?,?,?,4,false)",
        u,
        "existing",
        "Usuario existente",
        "hash-preservado");
    old.update("INSERT INTO role_grant(user_id,role,lab_id) VALUES (?,'TECNICO',?)", u, l);
    org.flywaydb.core.Flyway.configure().dataSource(url, "postgres", "").load().migrate();
    assertEquals(
        "hash-preservado",
        old.queryForObject("SELECT password_hash FROM app_user WHERE id=?", String.class, u));
    assertEquals(
        4, old.queryForObject("SELECT version FROM app_user WHERE id=?", Integer.class, u));
    assertEquals(
        "Laboratorio existente",
        old.queryForObject("SELECT name FROM lab WHERE id=?", String.class, l));
    assertEquals(
        1, old.queryForObject("SELECT count(*) FROM role_grant WHERE user_id=?", Integer.class, u));
    assertEquals(0, old.queryForObject("SELECT count(*) FROM equipment", Integer.class));
  }

  @Test
  void upgradeFromInventoryPreservesEquipmentAndEnablesServiceTables() {
    String database = "service_upgrade_" + UUID.randomUUID().toString().replace("-", "");
    db.execute("CREATE DATABASE " + database);
    String url = pg.getJdbcUrl("postgres", database);
    var old = new JdbcTemplate(
        new org.springframework.jdbc.datasource.DriverManagerDataSource(url, "postgres", ""));
    org.flywaydb.core.Flyway.configure().dataSource(url, "postgres", "")
        .target("2").load().migrate();
    UUID labId = UUID.randomUUID(), equipmentId = UUID.randomUUID();
    old.update("INSERT INTO lab(id,code,name) VALUES (?,?,?)", labId, "EXISTENTE", "Laboratorio con inventario");
    old.update("INSERT INTO equipment(id,code,lab_id,name,category,status) VALUES (?,?,?,?,?,?)",
        equipmentId, "EQ-000123", labId, "Equipo conservado", "COMPUTADORA", "OPERATIVO");
    org.flywaydb.core.Flyway.configure().dataSource(url, "postgres", "").load().migrate();
    assertEquals("Equipo conservado", old.queryForObject(
        "SELECT name FROM equipment WHERE id=?", String.class, equipmentId));
    assertEquals("5", old.queryForObject(
        "SELECT version FROM flyway_schema_history WHERE success=true ORDER BY installed_rank DESC LIMIT 1", String.class));
    assertEquals(0, old.queryForObject("SELECT count(*) FROM incident", Integer.class));
    assertEquals(0, old.queryForObject("SELECT count(*) FROM maintenance_order", Integer.class));
  }

  String postJson(String url, MockHttpSession s, Object body) throws Exception {
    return mvc.perform(post(url).session(s).with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(body)))
        .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
  }

  int version(String table, String id) {
    return db.queryForObject("SELECT version FROM " + table + " WHERE id=?", Integer.class, UUID.fromString(id));
  }

  @Test
  void preventivePlanGeneratesOneAuditedOrderAndKeepsAccessBoundaries() throws Exception {
    var admin=login("admin",FINAL);
    var tech=account("TECNICO",true);
    var viewer=account("DOCENTE",true);
    var viewSession=login(viewer.username(),FINAL);
    String equipmentId=id(create(admin,data(lab)));
    String today=java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).toString();
    var input=Map.of("equipmentId",equipmentId,"assignedId",tech.id(),"intervalDays",30,
        "nextDue",today,"checklist","Limpiar ventiladores y revisar conexiones");
    mvc.perform(post("/api/v1/preventive-plans").session(viewSession).with(csrf())
        .contentType("application/json").content(json.writeValueAsString(input)))
        .andExpect(status().isForbidden());
    String planId=id(postJson("/api/v1/preventive-plans",admin,input));
    mvc.perform(get("/api/v1/preventive-plans").session(viewSession)).andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(0));
    String orderId=id(postJson("/api/v1/preventive-plans/"+planId+"/generate",admin,Map.of()));
    assertEquals(1,db.queryForObject("SELECT count(*) FROM maintenance_order WHERE plan_id=?",Integer.class,UUID.fromString(planId)));
    assertEquals(UUID.fromString(planId),db.queryForObject("SELECT plan_id FROM maintenance_order WHERE id=?",UUID.class,UUID.fromString(orderId)));
    mvc.perform(post("/api/v1/preventive-plans/"+planId+"/generate").session(admin).with(csrf())
        .contentType("application/json").content("{}"))
        .andExpect(status().isConflict());
    assertEquals(1,db.queryForObject("SELECT count(*) FROM maintenance_order WHERE plan_id=?",Integer.class,UUID.fromString(planId)));
    assertEquals(today,db.queryForObject("SELECT plan_due FROM maintenance_order WHERE id=?",java.sql.Date.class,UUID.fromString(orderId)).toLocalDate().toString());
    assertEquals(today,db.queryForObject("SELECT next_due FROM preventive_plan WHERE id=?",java.sql.Date.class,UUID.fromString(planId)).toLocalDate().minusDays(30).toString());
    mvc.perform(put("/api/v1/preventive-plans/"+planId).session(admin).with(csrf())
        .contentType("application/json").content(json.writeValueAsString(Map.of(
            "assignedId",tech.id(),"intervalDays",30,"nextDue",today,
            "checklist","Revisar conectores", "active",false,"version",0))))
        .andExpect(status().isConflict());
  }

  @Test
  void incidentAndCorrectiveOrderKeepAuditCostsAndRoleBoundaries() throws Exception {
    var admin = login("admin", FINAL);
    String equipmentId = id(create(admin, data(lab)));
    var reporter = account("DOCENTE", true);
    var other = account("DOCENTE", true);
    var tech = account("TECNICO", true);
    var docSession = login(reporter.username(), FINAL);
    var techSession = login(tech.username(), FINAL);
    String incidentId = id(postJson("/api/v1/incidents", docSession,
        Map.of("equipmentId", equipmentId, "title", "Pantalla sin señal",
            "description", "La pantalla no muestra imagen al encender.")));

    mvc.perform(get("/api/v1/incidents/" + incidentId).session(login(other.username(), FINAL)))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/incidents/" + incidentId).session(techSession))
        .andExpect(status().isForbidden());
    mvc.perform(post("/api/v1/incidents/" + incidentId + "/transition").session(docSession)
            .with(csrf()).contentType("application/json").content(json.writeValueAsString(
                Map.of("status", "ASIGNADA", "version", 0, "note", "Quiero asignar al técnico", "assignedId", tech.id()))))
        .andExpect(status().isForbidden());

    postJson("/api/v1/incidents/" + incidentId + "/transition", admin,
        Map.of("status", "ASIGNADA", "version", 0, "note", "Asignación para diagnóstico técnico",
            "priority", "ALTA", "assignedId", tech.id()));
    mvc.perform(get("/api/v1/incidents/" + incidentId).session(techSession))
        .andExpect(status().isOk());
    postJson("/api/v1/incidents/" + incidentId + "/transition", techSession,
        Map.of("status", "EN_ATENCION", "version", 1, "note", "Se inició la revisión del monitor"));

    String orderId = id(postJson("/api/v1/maintenance", admin,
        Map.of("equipmentId", equipmentId, "kind", "CORRECTIVA", "incidentId", incidentId,
            "assignedId", tech.id(), "scheduledFor", java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).plusDays(1).toString(), "checklist", "Comprobar conectores",
            "reason", "Falla de pantalla reportada")));
    mvc.perform(post("/api/v1/incidents/" + incidentId + "/transition").session(techSession)
        .with(csrf()).contentType("application/json").content(json.writeValueAsString(
            Map.of("status", "RESUELTA", "version", 2, "note", "Fin de atención técnica",
                "diagnosis", "Cable desconectado", "resolution", "Conector ajustado"))))
        .andExpect(status().isConflict());

    postJson("/api/v1/maintenance/" + orderId + "/costs", techSession,
        Map.of("kind", "REPUESTO", "concept", "Cable HDMI", "quantity", 2,
            "unitPrice", 22.50, "version", 0));
    assertEquals(0, new java.math.BigDecimal("45.00").compareTo(db.queryForObject(
        "SELECT total FROM maintenance_cost WHERE order_id=?", java.math.BigDecimal.class, UUID.fromString(orderId))));
    postJson("/api/v1/maintenance/" + orderId + "/transition", techSession,
        Map.of("status", "EN_EJECUCION", "version", 1, "note", "Inició mantenimiento correctivo"));
    postJson("/api/v1/maintenance/" + orderId + "/transition", techSession,
        Map.of("status", "FINALIZADA", "version", 2, "note", "Trabajo técnico terminado",
            "workDone", "Se reemplazó el cable dañado", "result", "Imagen restablecida"));
    postJson("/api/v1/maintenance/" + orderId + "/transition", admin,
        Map.of("status", "VERIFICADA", "version", 3, "note", "Resultado revisado y validado"));
    mvc.perform(post("/api/v1/maintenance/" + orderId + "/costs").session(techSession)
        .with(csrf()).contentType("application/json").content(json.writeValueAsString(
            Map.of("kind", "OTRO", "concept", "Costo tardío", "quantity", 1,
                "unitPrice", 1, "version", 4))))
        .andExpect(status().isConflict());
    postJson("/api/v1/incidents/" + incidentId + "/transition", techSession,
        Map.of("status", "RESUELTA", "version", 2, "note", "Se verificó el funcionamiento",
            "diagnosis", "Cable HDMI defectuoso", "resolution", "Cable reemplazado y probado"));
    postJson("/api/v1/incidents/" + incidentId + "/transition", admin,
        Map.of("status", "CERRADA", "version", 3, "note", "Servicio revisado por encargado"));
    assertEquals(5, db.queryForObject("SELECT count(*) FROM incident_event WHERE incident_id=?", Integer.class, UUID.fromString(incidentId)));
    assertEquals(4, db.queryForObject("SELECT count(*) FROM maintenance_event WHERE order_id=?", Integer.class, UUID.fromString(orderId)));
    mvc.perform(get("/api/v1/maintenance/" + orderId).session(docSession)).andExpect(status().isForbidden());
    String today=java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).toString();
    mvc.perform(get("/api/v1/reports/summary").param("labId",lab.toString())
        .param("from",today).param("to",today).session(admin))
        .andExpect(status().isOk()).andExpect(jsonPath("$.incidentsCreated").isNumber())
        .andExpect(jsonPath("$.verifiedCostPen").isNumber());
    mvc.perform(get("/api/v1/reports/summary").param("labId",lab.toString())
        .param("from",today).param("to",today).session(docSession))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/reports/equipment.csv").param("labId",lab.toString())
        .param("from",today).param("to",today).session(admin))
        .andExpect(status().isOk()).andExpect(header().string("Content-Disposition",
            org.hamcrest.Matchers.containsString("SIGMALAB_equipos")));
  }

  @Test
  void reservationsAreScopedAndDatabasePreventsOverlapsIncludingEmergencyBlocks() throws Exception {
    UUID calendarLab = UUID.randomUUID();
    db.update("INSERT INTO lab(id,code,name,location,capacity) VALUES (?,?,?,?,?)", calendarLab,
        "CAL-" + calendarLab.toString().substring(0,8), "Laboratorio de agenda", "Pabellón", 30);
    var admin = login("admin", FINAL);
    var docentes = new ArrayList<MockHttpSession>();
    for(int n=0;n<2;n++) {
      String name="calendar"+UUID.randomUUID().toString().substring(0,8);
      users.create(new Identity.Create(name,"Docente de prueba",INITIAL,
          List.of(new Identity.Grant("DOCENTE",calendarLab))),"admin");
      users.changePassword(name,INITIAL,FINAL);
      docentes.add(login(name,FINAL));
    }
    mvc.perform(put("/api/v1/calendar/hours/"+calendarLab).session(docentes.get(0))
        .with(csrf()).contentType("application/json").content("[]"))
        .andExpect(status().isForbidden());
    List<Map<String,Object>> days=new ArrayList<>();
    for(int day=1;day<=7;day++) days.add(Map.of("weekday",day,"opens","08:00","closes","20:00"));
    mvc.perform(put("/api/v1/calendar/hours/"+calendarLab).session(admin).with(csrf())
        .contentType("application/json").content(json.writeValueAsString(days)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));
    var day=java.time.ZonedDateTime.now(java.time.ZoneId.of("America/Lima")).plusDays(2)
        .withHour(10).withMinute(0).withSecond(0).withNano(0);
    var reservation=new LinkedHashMap<String,Object>();
    reservation.put("labId",calendarLab);reservation.put("activity","Clase de sistemas");
    reservation.put("startsAt",day.toInstant().toString());
    reservation.put("endsAt",day.plusHours(2).toInstant().toString());
    reservation.put("attendees",24);reservation.put("notes","");
    String first=id(postJson("/api/v1/calendar/reservations",docentes.get(0),reservation));
    String second=id(postJson("/api/v1/calendar/reservations",docentes.get(1),reservation));
    mvc.perform(get("/api/v1/calendar/reservations/"+first).session(docentes.get(1)))
        .andExpect(status().isForbidden());
    postJson("/api/v1/calendar/reservations/"+first+"/decision",admin,
        Map.of("action","APROBADA","version",0,"reason","Horario revisado y aprobado"));
    String studentName="student"+UUID.randomUUID().toString().substring(0,8);
    users.create(new Identity.Create(studentName,"Estudiante de prueba",INITIAL,
        List.of(new Identity.Grant("ESTUDIANTE",calendarLab))),"admin");
    users.changePassword(studentName,INITIAL,FINAL);
    var student=login(studentName,FINAL);
    mvc.perform(get("/api/v1/calendar/reservations").param("labId",calendarLab.toString()).session(student))
        .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.items[0].requester_id").value(org.hamcrest.Matchers.nullValue()));
    mvc.perform(get("/api/v1/calendar/reservations/"+first).session(student))
        .andExpect(status().isForbidden());
    mvc.perform(put("/api/v1/calendar/hours/"+calendarLab).session(admin).with(csrf())
        .contentType("application/json").content("[]"))
        .andExpect(status().isConflict());
    mvc.perform(put("/api/v1/laboratories/"+calendarLab).session(admin).with(csrf())
        .contentType("application/json").content(json.writeValueAsString(Map.of(
            "code","CAL-"+calendarLab.toString().substring(0,8),"name","Laboratorio de agenda",
            "location","Pabellón","capacity",1,"active",true,"version",0))))
        .andExpect(status().isConflict());
    mvc.perform(post("/api/v1/calendar/reservations/"+second+"/decision").session(admin)
        .with(csrf()).contentType("application/json").content(json.writeValueAsString(
            Map.of("action","APROBADA","version",0,"reason","Intento de cruce de horarios"))))
        .andExpect(status().isConflict());
    var adjacent=new LinkedHashMap<>(reservation);
    adjacent.put("startsAt",day.plusHours(2).toInstant().toString());
    adjacent.put("endsAt",day.plusHours(4).toInstant().toString());
    postJson("/api/v1/calendar/reservations/direct",admin,
        Map.of("booking",adjacent,"reason","Registro operativo de demostración"));
    var block=Map.of("labId",calendarLab,"startsAt",day.toInstant().toString(),
        "endsAt",day.plusHours(2).toInstant().toString(),"reason","Cierre urgente por revisión técnica",
        "emergency",false);
    mvc.perform(post("/api/v1/calendar/blocks").session(admin).with(csrf())
        .contentType("application/json").content(json.writeValueAsString(block)))
        .andExpect(status().isConflict());
    var urgent=new LinkedHashMap<String,Object>(block);urgent.put("emergency",true);
    postJson("/api/v1/calendar/blocks",admin,urgent);
    assertEquals("CANCELADA",db.queryForObject("SELECT status FROM reservation WHERE id=?",
        String.class,UUID.fromString(first)));
    assertEquals("SOLICITADA",db.queryForObject("SELECT status FROM reservation WHERE id=?",
        String.class,UUID.fromString(second)));
    assertEquals(2,db.queryForObject("SELECT count(*) FROM calendar_occupancy WHERE lab_id=? AND active",
        Integer.class,calendarLab));
    assertEquals(1,db.queryForObject("SELECT count(*) FROM pg_constraint WHERE conname='calendar_no_overlap'",
        Integer.class));
  }

  @Test
  void emptyReportUsesNullDenominatorsAndCsvEscapesSpreadsheetFormulas() throws Exception {
    UUID reportLab=UUID.randomUUID();
    db.update("INSERT INTO lab(id,code,name) VALUES (?,?,?)",reportLab,
        "R-"+reportLab.toString().substring(0,8),"Laboratorio de reporte");
    var admin=login("admin",FINAL);
    String today=java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")).toString();
    mvc.perform(get("/api/v1/reports/summary").param("labId",reportLab.toString())
        .param("from",today).param("to",today).session(admin))
        .andExpect(status().isOk()).andExpect(jsonPath("$.firstAttentionHours")
            .value(org.hamcrest.Matchers.nullValue()))
        .andExpect(jsonPath("$.completeFollowupPercent")
            .value(org.hamcrest.Matchers.nullValue()));
    var equipment=data(reportLab);equipment.put("name","=SUM(1+1)");
    create(admin,equipment);
    String csv=mvc.perform(get("/api/v1/reports/equipment.csv")
        .param("labId",reportLab.toString()).param("from",today).param("to",today)
        .session(admin)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    assertTrue(csv.contains("\"'=SUM(1+1)\""));
  }
}
