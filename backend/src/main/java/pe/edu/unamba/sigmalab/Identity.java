package pe.edu.unamba.sigmalab;

import static org.springframework.http.HttpStatus.*;

import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class Identity implements UserDetailsService, ApplicationRunner {
  final JdbcTemplate db;
  final PasswordEncoder passwords;
  final String bootstrap;
  static final Set<String> ROLES = Set.of("ADMIN", "ENCARGADO", "TECNICO", "DOCENTE", "ESTUDIANTE");

  public Identity(
      JdbcTemplate db,
      PasswordEncoder passwords,
      @Value("${sigmalab.bootstrap-password}") String bootstrap) {
    this.db = db;
    this.passwords = passwords;
    this.bootstrap = bootstrap;
  }

  public record Grant(@NotBlank String role, UUID labId) {}

  public record Account(
      UUID id,
      String username,
      String name,
      boolean active,
      boolean mustChange,
      int version,
      List<Grant> grants) {}

  public record Create(
      @NotBlank @Pattern(regexp = "[a-z0-9._-]{3,50}") String username,
      @NotBlank @Size(max = 120) String name,
      @NotBlank String password,
      @NotEmpty List<@jakarta.validation.Valid Grant> grants) {}

  public record Update(
      @NotBlank @Size(max = 120) String name,
      boolean active,
      @Min(0) int version,
      @NotEmpty List<@jakarta.validation.Valid Grant> grants) {}

  public static class Principal extends User {
    final int version;

    public Principal(Account a, String hash) {
      super(
          a.username(),
          hash,
          a.active(),
          true,
          true,
          true,
          a.grants().stream().map(g -> new SimpleGrantedAuthority("ROLE_" + g.role())).toList());
      version = a.version();
    }
  }

  List<Grant> grants(UUID id) {
    return db.query(
        "SELECT role,lab_id FROM role_grant WHERE user_id=? ORDER BY role,lab_id",
        (r, n) -> new Grant(r.getString(1), r.getObject(2, UUID.class)),
        id);
  }

  Account map(ResultSet r, int n) throws SQLException {
    UUID id = r.getObject("id", UUID.class);
    return new Account(
        id,
        r.getString("username"),
        r.getString("display_name"),
        r.getBoolean("active"),
        r.getBoolean("must_change"),
        r.getInt("version"),
        grants(id));
  }

  public Account byName(String name) {
    return db.query("SELECT * FROM app_user WHERE username=?", this::map, name).stream()
        .findFirst()
        .orElseThrow(() -> new UsernameNotFoundException("Cuenta no disponible"));
  }

  public Account byId(UUID id) {
    return db.query("SELECT * FROM app_user WHERE id=?", this::map, id).stream()
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Cuenta no encontrada"));
  }

  public List<Account> list() {
    return db.query("SELECT * FROM app_user ORDER BY created_at,username", this::map);
  }

  @Override
  public UserDetails loadUserByUsername(String name) {
    Account a = byName(name);
    return new Principal(
        a,
        db.queryForObject("SELECT password_hash FROM app_user WHERE id=?", String.class, a.id()));
  }

  void lock() {
    db.queryForObject("SELECT id FROM app_lock WHERE id=1 FOR UPDATE", Integer.class);
  }

  public void audit(String actor, String action, String target, String detail) {
    db.update(
        "INSERT INTO audit_event(actor,action,target,detail) VALUES (?,?,?,?)",
        actor,
        action,
        target,
        detail);
  }

  static void validatePassword(String p) {
    if (p == null || p.length() < 12 || p.getBytes(StandardCharsets.UTF_8).length > 72)
      throw new ResponseStatusException(
          BAD_REQUEST, "La clave requiere al menos 12 caracteres y como máximo 72 bytes UTF-8.");
  }

  void validateGrants(List<Grant> gs) {
    if (gs == null || gs.isEmpty())
      throw new ResponseStatusException(BAD_REQUEST, "Asigne al menos un rol.");
    Set<String> seen = new HashSet<>();
    for (Grant g : gs) {
      if (!ROLES.contains(g.role()) || g.role().equals("ADMIN") != (g.labId() == null))
        throw new ResponseStatusException(BAD_REQUEST, "Rol o ámbito inválido.");
      if (!seen.add(g.role() + ":" + g.labId()))
        throw new ResponseStatusException(BAD_REQUEST, "Rol duplicado.");
      if (g.labId() != null
          && db.queryForObject(
                  "SELECT count(*) FROM lab WHERE id=? AND active", Integer.class, g.labId())
              == 0) throw new ResponseStatusException(BAD_REQUEST, "Laboratorio no disponible.");
    }
  }

  void insertGrants(UUID id, List<Grant> gs) {
    for (Grant g : gs)
      db.update(
          "INSERT INTO role_grant(user_id,role,lab_id) VALUES (?,?,?)", id, g.role(), g.labId());
  }

  @Transactional
  public Account create(Create c, String actor) {
    lock();
    validatePassword(c.password());
    validateGrants(c.grants());
    if (db.queryForObject(
            "SELECT count(*) FROM app_user WHERE username=?", Integer.class, c.username())
        > 0) throw new ResponseStatusException(CONFLICT, "El usuario ya existe.");
    UUID id = UUID.randomUUID();
    db.update(
        "INSERT INTO app_user(id,username,display_name,password_hash) VALUES (?,?,?,?)",
        id,
        c.username(),
        c.name().trim(),
        passwords.encode(c.password()));
    insertGrants(id, c.grants());
    audit(actor, "USER_CREATED", id.toString(), "Roles: " + c.grants());
    return byId(id);
  }

  @Transactional
  public Account update(UUID id, Update u, String actor) {
    lock();
    validateGrants(u.grants());
    Account old = byId(id);
    if (old.version() != u.version())
      throw new ResponseStatusException(CONFLICT, "La cuenta cambió. Actualice la lista.");
    boolean hadAdmin =
        old.active() && old.grants().stream().anyMatch(g -> g.role().equals("ADMIN"));
    boolean keepsAdmin = u.active() && u.grants().stream().anyMatch(g -> g.role().equals("ADMIN"));
    if (hadAdmin
        && !keepsAdmin
        && db.queryForObject(
                "SELECT count(DISTINCT u.id) FROM app_user u JOIN role_grant g ON g.user_id=u.id"
                    + " WHERE u.active AND g.role='ADMIN'",
                Integer.class)
            <= 1)
      throw new ResponseStatusException(
          CONFLICT, "No se puede desactivar ni quitar el rol al último administrador.");
    db.update(
        "UPDATE app_user SET display_name=?,active=?,version=version+1 WHERE id=?",
        u.name().trim(),
        u.active(),
        id);
    db.update("DELETE FROM role_grant WHERE user_id=?", id);
    insertGrants(id, u.grants());
    db.update("UPDATE reset_token SET used_at=now() WHERE user_id=? AND used_at IS NULL", id);
    audit(
        actor,
        "USER_UPDATED",
        id.toString(),
        "Activo: "
            + old.active()
            + " -> "
            + u.active()
            + "; roles: "
            + old.grants()
            + " -> "
            + u.grants());
    return byId(id);
  }

  @Transactional
  public void changePassword(String name, String current, String next) {
    lock();
    Account a = byName(name);
    validatePassword(next);
    String hash =
        db.queryForObject("SELECT password_hash FROM app_user WHERE id=?", String.class, a.id());
    if (current == null || !passwords.matches(current, hash))
      throw new ResponseStatusException(BAD_REQUEST, "La clave actual no es correcta.");
    if (passwords.matches(next, hash))
      throw new ResponseStatusException(BAD_REQUEST, "Use una clave diferente.");
    setPassword(a.id(), next);
    audit(name, "PASSWORD_CHANGED", a.id().toString(), "");
  }

  void setPassword(UUID id, String p) {
    db.update(
        "UPDATE app_user SET password_hash=?,must_change=FALSE,version=version+1 WHERE id=?",
        passwords.encode(p),
        id);
    db.update("UPDATE reset_token SET used_at=now() WHERE user_id=? AND used_at IS NULL", id);
  }

  static String digest(String x) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(x.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  @Transactional
  public Map<String, Object> reset(UUID id, String actor) {
    lock();
    Account a = byId(id);
    if (!a.active()) throw new ResponseStatusException(CONFLICT, "La cuenta está desactivada.");
    db.update("UPDATE reset_token SET used_at=now() WHERE user_id=? AND used_at IS NULL", id);
    byte[] random = new byte[32];
    new SecureRandom().nextBytes(random);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    Instant expires = Instant.now().plusSeconds(1800);
    db.update(
        "INSERT INTO reset_token(id,user_id,token_hash,expires_at) VALUES (?,?,?,?)",
        UUID.randomUUID(),
        id,
        digest(token),
        Timestamp.from(expires));
    db.update("UPDATE app_user SET version=version+1 WHERE id=?", id);
    audit(actor, "RESET_ISSUED", id.toString(), "Vence en 30 minutos");
    return Map.of("code", token, "expiresAt", expires.toString(), "username", a.username());
  }

  @Transactional
  public void redeem(String token, String password) {
    lock();
    validatePassword(password);
    if (token == null || token.length() > 200)
      throw new ResponseStatusException(BAD_REQUEST, "Código inválido o vencido.");
    List<UUID> ids =
        db.query(
            "SELECT r.user_id FROM reset_token r JOIN app_user u ON u.id=r.user_id WHERE"
                + " r.token_hash=? AND r.used_at IS NULL AND r.expires_at>now() AND u.active FOR"
                + " UPDATE OF r",
            (r, n) -> r.getObject(1, UUID.class),
            digest(token));
    if (ids.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "Código inválido o vencido.");
    setPassword(ids.getFirst(), password);
    audit("recovery", "PASSWORD_RECOVERED", ids.getFirst().toString(), "");
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    lock();
    if (db.queryForObject("SELECT count(*) FROM app_user", Integer.class) == 0) {
      validatePassword(bootstrap);
      UUID lab = UUID.randomUUID();
      db.update(
          "INSERT INTO lab(id,code,name) VALUES (?,?,?)",
          lab,
          "PILOTO",
          "Laboratorio piloto · por confirmar");
      create(
          new Create("admin", "Administrador", bootstrap, List.of(new Grant("ADMIN", null))),
          "bootstrap");
    }
  }
}
