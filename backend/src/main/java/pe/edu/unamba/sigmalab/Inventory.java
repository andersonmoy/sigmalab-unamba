package pe.edu.unamba.sigmalab;

import static org.springframework.http.HttpStatus.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class Inventory {
  final JdbcTemplate db;
  final Identity identity;
  final ObjectMapper json;
  static final Set<String> CATEGORIES =
      Set.of("COMPUTADORA", "MONITOR", "PROYECTOR", "IMPRESORA", "RED", "PERIFERICO", "OTRO");
  static final Set<String> STATES = Set.of("OPERATIVO", "AVERIADO", "MANTENIMIENTO", "BAJA");

  public Inventory(JdbcTemplate db, Identity identity, ObjectMapper json) {
    this.db = db;
    this.identity = identity;
    this.json = json;
  }

  public record Equipment(
      UUID id,
      String code,
      UUID labId,
      String name,
      String category,
      String brand,
      String model,
      String serial,
      String patrimonial,
      String position,
      String notes,
      String status,
      int version,
      Instant createdAt,
      Instant updatedAt) {}

  public record Input(
      @NotNull UUID labId,
      @NotBlank @Size(max = 120) String name,
      @NotBlank String category,
      @NotNull @Size(max = 80) String brand,
      @NotNull @Size(max = 80) String model,
      @NotNull @Size(max = 100) String serial,
      @NotNull @Size(max = 60) String patrimonial,
      @NotNull @Size(max = 100) String position,
      @NotNull @Size(max = 2000) String notes,
      @NotBlank String status,
      @NotNull @Min(0) Integer version,
      @NotBlank @Size(min = 8, max = 500) String reason) {}

  public record LabInput(
      @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{2,30}") String code,
      @NotBlank @Size(max = 120) String name,
      @NotNull @Size(max = 160) String location,
      @NotNull @Min(0) @Max(1000) Integer capacity,
      boolean active,
      @NotNull @Min(0) Integer version) {}

  Identity.Account user(Principal p) {
    return identity.byName(p.getName());
  }

  boolean admin(Identity.Account a) {
    return a.grants().stream().anyMatch(g -> g.role().equals("ADMIN"));
  }

  boolean allowed(Identity.Account a, UUID lab, boolean write) {
    return admin(a)
        || a.grants().stream()
            .anyMatch(
                g ->
                    lab.equals(g.labId())
                        && (!write || Set.of("ENCARGADO", "TECNICO").contains(g.role())));
  }

  void require(boolean ok) {
    if (!ok) throw new ResponseStatusException(FORBIDDEN, "No tienes permiso para esta operación.");
  }

  void lock() {
    db.queryForObject("SELECT id FROM app_lock WHERE id=1 FOR UPDATE", Integer.class);
  }

  void activeLab(UUID id) {
    var x = db.queryForList("SELECT active FROM lab WHERE id=?", id);
    if (x.isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Laboratorio no encontrado.");
    if (!Boolean.TRUE.equals(x.get(0).get("active")))
      throw new ResponseStatusException(CONFLICT, "El laboratorio está inactivo.");
  }

  Equipment map(ResultSet r, int n) throws SQLException {
    return new Equipment(
        r.getObject("id", UUID.class),
        r.getString("code"),
        r.getObject("lab_id", UUID.class),
        r.getString("name"),
        r.getString("category"),
        r.getString("brand"),
        r.getString("model"),
        r.getString("serial"),
        r.getString("patrimonial"),
        r.getString("position"),
        r.getString("notes"),
        r.getString("status"),
        r.getInt("version"),
        r.getTimestamp("created_at").toInstant(),
        r.getTimestamp("updated_at").toInstant());
  }

  Equipment find(UUID id) {
    return db.query("SELECT * FROM equipment WHERE id=?", this::map, id).stream()
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Equipo no encontrado."));
  }

  String encode(Object o) {
    try {
      return json.writeValueAsString(o);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }

  void history(Equipment before, Equipment after, String actor, String action, String reason) {
    db.update(
        "INSERT INTO equipment_history(equipment_id,actor,action,reason,before_data,after_data)"
            + " VALUES (?,?,?,?,?::jsonb,?::jsonb)",
        after.id(),
        actor,
        action,
        reason,
        before == null ? null : encode(before),
        encode(after));
    db.update(
        "INSERT INTO audit_event(actor,action,target,detail) VALUES (?,?,?,?)",
        actor,
        action,
        after.code(),
        reason);
  }

  void validate(Input x) {
    if (!CATEGORIES.contains(x.category())
        || !STATES.contains(x.status())
        || x.reason().strip().length() < 8)
      throw new ResponseStatusException(
          BAD_REQUEST, "Revisa categoría, estado y motivo (mínimo 8 caracteres).");
  }

  void uniquePatrimonial(String p, UUID id) {
    if (!p.isBlank()
        && db.queryForObject(
                "SELECT count(*) FROM equipment WHERE lower(patrimonial)=lower(?) AND id<>?",
                Long.class,
                p.strip(),
                id)
            > 0)
      throw new ResponseStatusException(CONFLICT, "El código patrimonial ya está registrado.");
  }

  @GetMapping("/inventory")
  Map<String, Object> list(
      Principal p,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(required = false) UUID labId,
      @RequestParam(defaultValue = "") String status,
      @RequestParam(defaultValue = "0") int page) {
    if (q.length() > 120
        || page < 0
        || page > 100000
        || (!status.isEmpty() && !STATES.contains(status)))
      throw new ResponseStatusException(BAD_REQUEST, "Filtro inválido.");
    var a = user(p);
    if (labId != null) require(allowed(a, labId, false));
    String where =
        " WHERE (? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=? AND g.lab_id=e.lab_id))"
            + " AND position(lower(?) in lower(e.code||' '||e.name||' '||e.serial||'"
            + " '||e.patrimonial||' '||e.position))>0";
    List<Object> args = new ArrayList<>(List.of(admin(a), a.id(), q.strip()));
    if (labId != null) {
      where += " AND e.lab_id=?";
      args.add(labId);
    }
    if (!status.isEmpty()) {
      where += " AND e.status=?";
      args.add(status);
    }
    long total =
        db.queryForObject("SELECT count(*) FROM equipment e" + where, Long.class, args.toArray());
    args.add(page * 25);
    var rows =
        db.query(
            "SELECT e.* FROM equipment e" + where + " ORDER BY e.code LIMIT 25 OFFSET ?",
            this::map,
            args.toArray());
    return Map.of("items", rows, "total", total, "page", page, "size", 25);
  }

  @GetMapping("/inventory/summary")
  Map<String, Object> summary(Principal p) {
    var a = user(p);
    var rows =
        db.queryForList(
            "SELECT e.status,count(*) AS total FROM equipment e WHERE (? OR EXISTS(SELECT 1 FROM"
                + " role_grant g WHERE g.user_id=? AND g.lab_id=e.lab_id)) GROUP BY e.status",
            admin(a),
            a.id());
    Map<String, Long> counts = new LinkedHashMap<>();
    for (String s : List.of("OPERATIVO", "AVERIADO", "MANTENIMIENTO", "BAJA")) counts.put(s, 0L);
    for (var row : rows)
      counts.put((String) row.get("status"), ((Number) row.get("total")).longValue());
    return Map.of(
        "counts", counts, "total", counts.values().stream().mapToLong(Long::longValue).sum());
  }

  @GetMapping("/inventory/{id}")
  Equipment detail(@PathVariable UUID id, Principal p) {
    var e = find(id);
    require(allowed(user(p), e.labId(), false));
    return e;
  }

  @GetMapping("/inventory/{id}/history")
  Map<String, Object> events(
      @PathVariable UUID id, Principal p, @RequestParam(defaultValue = "0") int page) {
    detail(id, p);
    if (page < 0 || page > 100000)
      throw new ResponseStatusException(BAD_REQUEST, "Página inválida.");
    return Map.of(
        "items",
        db.queryForList(
            "SELECT id,actor,action,reason,before_data::text AS before,after_data::text AS after,at"
                + " FROM equipment_history WHERE equipment_id=? ORDER BY id DESC LIMIT 25 OFFSET ?",
            id,
            page * 25),
        "total",
        db.queryForObject(
            "SELECT count(*) FROM equipment_history WHERE equipment_id=?", Long.class, id));
  }

  @PostMapping("/inventory")
  @ResponseStatus(CREATED)
  @Transactional
  Equipment create(@Valid @RequestBody Input x, Principal p) {
    lock();
    var a = user(p);
    require(allowed(a, x.labId(), true));
    activeLab(x.labId());
    validate(x);
    UUID id = UUID.randomUUID();
    uniquePatrimonial(x.patrimonial(), id);
    String code =
        String.format(
            Locale.ROOT,
            "EQ-%06d",
            db.queryForObject("SELECT nextval('equipment_code_seq')", Long.class));
    db.update(
        "INSERT INTO"
            + " equipment(id,code,lab_id,name,category,brand,model,serial,patrimonial,position,notes,status)"
            + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
        id,
        code,
        x.labId(),
        x.name().strip(),
        x.category(),
        x.brand().strip(),
        x.model().strip(),
        x.serial().strip(),
        x.patrimonial().strip(),
        x.position().strip(),
        x.notes().strip(),
        x.status());
    var e = find(id);
    history(null, e, p.getName(), "EQUIPMENT_CREATED", x.reason().strip());
    return e;
  }

  @PutMapping("/inventory/{id}")
  @Transactional
  Equipment update(@PathVariable UUID id, @Valid @RequestBody Input x, Principal p) {
    lock();
    var before = find(id);
    var a = user(p);
    require(allowed(a, before.labId(), true));
    require(allowed(a, x.labId(), true));
    if (!x.labId().equals(before.labId())) require(admin(a));
    activeLab(x.labId());
    validate(x);
    if (before.version() != x.version())
      throw new ResponseStatusException(
          CONFLICT, "Otro usuario modificó este equipo. Cierra y vuelve a abrir la ficha.");
    if (before.status().equals("BAJA") && !x.status().equals("BAJA"))
      throw new ResponseStatusException(
          CONFLICT, "Un equipo dado de baja no puede volver a servicio.");
    uniquePatrimonial(x.patrimonial(), id);
    db.update(
        "UPDATE equipment SET"
            + " lab_id=?,name=?,category=?,brand=?,model=?,serial=?,patrimonial=?,position=?,notes=?,status=?,version=version+1,updated_at=now()"
            + " WHERE id=?",
        x.labId(),
        x.name().strip(),
        x.category(),
        x.brand().strip(),
        x.model().strip(),
        x.serial().strip(),
        x.patrimonial().strip(),
        x.position().strip(),
        x.notes().strip(),
        x.status(),
        id);
    var e = find(id);
    history(before, e, p.getName(), "EQUIPMENT_UPDATED", x.reason().strip());
    return e;
  }

  @PostMapping("/laboratories")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String, Object> createLab(@Valid @RequestBody LabInput x, Principal p) {
    lock();
    require(admin(user(p)));
    UUID id = UUID.randomUUID();
    checkLabCode(x.code(), id);
    db.update(
        "INSERT INTO lab(id,code,name,active,location,capacity) VALUES (?,?,?,?,?,?)",
        id,
        x.code().toUpperCase(Locale.ROOT),
        x.name().strip(),
        x.active(),
        x.location().strip(),
        x.capacity());
    labAudit(id, p, "LAB_CREATED");
    return db.queryForMap("SELECT * FROM lab WHERE id=?", id);
  }

  @PutMapping("/laboratories/{id}")
  @Transactional
  Map<String, Object> editLab(@PathVariable UUID id, @Valid @RequestBody LabInput x, Principal p) {
    lock();
    require(admin(user(p)));
    var rows = db.queryForList("SELECT * FROM lab WHERE id=?", id);
    if (rows.isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Laboratorio no encontrado.");
    if (((Number) rows.get(0).get("version")).intValue() != x.version())
      throw new ResponseStatusException(CONFLICT, "El laboratorio cambió. Recarga la lista.");
    checkLabCode(x.code(), id);
    if (!x.active()
        && db.queryForObject(
                "SELECT count(*) FROM equipment WHERE lab_id=? AND status<>'BAJA'", Long.class, id)
            > 0)
      throw new ResponseStatusException(
          CONFLICT, "Traslada o da de baja los equipos antes de desactivar el laboratorio.");
    if (db.queryForObject("SELECT count(*) FROM reservation WHERE lab_id=? AND status='APROBADA'"
            + " AND starts_at>now() AND (attendees>? OR ?=false)",Long.class,id,x.capacity(),x.active())>0)
      throw new ResponseStatusException(CONFLICT,
          "Hay reservas aprobadas que excederían el nuevo aforo o impiden desactivar el laboratorio.");
    db.update(
        "UPDATE lab SET code=?,name=?,active=?,location=?,capacity=?,version=version+1 WHERE id=?",
        x.code().toUpperCase(Locale.ROOT),
        x.name().strip(),
        x.active(),
        x.location().strip(),
        x.capacity(),
        id);
    labAudit(id, p, "LAB_UPDATED");
    return db.queryForMap("SELECT * FROM lab WHERE id=?", id);
  }

  void checkLabCode(String code, UUID id) {
    if (db.queryForObject(
            "SELECT count(*) FROM lab WHERE lower(code)=lower(?) AND id<>?", Long.class, code, id)
        > 0) throw new ResponseStatusException(CONFLICT, "El código del laboratorio ya existe.");
  }

  void labAudit(UUID id, Principal p, String action) {
    db.update(
        "INSERT INTO audit_event(actor,action,target,detail) VALUES (?,?,?,?)",
        p.getName(),
        action,
        id.toString(),
        "Laboratorio: "
            + db.queryForObject(
                "SELECT code || ' · ' || name FROM lab WHERE id=?", String.class, id));
  }
}
