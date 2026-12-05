package pe.edu.unamba.sigmalab;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class Api {
  final Identity users;
  final JdbcTemplate db;

  public Api(Identity users, JdbcTemplate db) {
    this.users = users;
    this.db = db;
  }

  @GetMapping("/auth/csrf")
  Map<String, String> csrf(CsrfToken t) {
    return Map.of("token", t.getToken(), "headerName", t.getHeaderName());
  }

  @GetMapping("/auth/me")
  Identity.Account me(Principal p) {
    return users.byName(p.getName());
  }

  public record Change(@NotBlank String currentPassword, @NotBlank String newPassword) {}

  public record Redeem(@NotBlank @Size(max = 200) String code, @NotBlank String newPassword) {}

  @PostMapping("/auth/change-password")
  ResponseEntity<Void> change(@Valid @RequestBody Change c, Principal p, HttpServletRequest q) {
    users.changePassword(p.getName(), c.currentPassword(), c.newPassword());
    q.getSession().invalidate();
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/auth/redeem-reset")
  ResponseEntity<Void> redeem(@Valid @RequestBody Redeem r) {
    users.redeem(r.code(), r.newPassword());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/admin/users")
  List<Identity.Account> list() {
    return users.list();
  }

  @PostMapping("/admin/users")
  ResponseEntity<Identity.Account> create(@Valid @RequestBody Identity.Create c, Principal p) {
    return ResponseEntity.status(201).body(users.create(c, p.getName()));
  }

  @PutMapping("/admin/users/{id}")
  Identity.Account update(
      @PathVariable UUID id, @Valid @RequestBody Identity.Update u, Principal p) {
    return users.update(id, u, p.getName());
  }

  @PostMapping("/admin/users/{id}/reset-access")
  Map<String, Object> reset(@PathVariable UUID id, Principal p) {
    return users.reset(id, p.getName());
  }

  @GetMapping("/laboratories")
  List<Map<String, Object>> labs(Principal p) {
    Identity.Account a = users.byName(p.getName());
    if (a.grants().stream().anyMatch(g -> g.role().equals("ADMIN")))
      return db.queryForList(
          "SELECT id,code,name,active,location,capacity,version FROM lab ORDER BY code");
    return db.queryForList(
        "SELECT DISTINCT l.id,l.code,l.name,l.active,l.location,l.capacity,l.version FROM lab l"
            + " JOIN role_grant g ON g.lab_id=l.id WHERE g.user_id=? ORDER BY l.code",
        a.id());
  }

  @GetMapping("/admin/audit")
  List<Map<String, Object>> audit(@RequestParam(defaultValue = "0") int page) {
    if (page < 0 || page > 100000)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Página inválida.");
    return db.queryForList(
        "SELECT id,actor,action,target,detail,at FROM audit_event ORDER BY id DESC LIMIT 50 OFFSET"
            + " ?",
        page * 50);
  }
}
