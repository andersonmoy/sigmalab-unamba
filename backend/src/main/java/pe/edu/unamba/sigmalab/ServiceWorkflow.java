package pe.edu.unamba.sigmalab;

import static org.springframework.http.HttpStatus.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class ServiceWorkflow {
  final JdbcTemplate db;
  final Identity identity;
  final Inventory inventory;

  ServiceWorkflow(JdbcTemplate db, Identity identity, Inventory inventory) {
    this.db = db;
    this.identity = identity;
    this.inventory = inventory;
  }

  record Report(@NotNull UUID equipmentId, @NotBlank @Size(max = 120) String title,
      @NotBlank @Size(min = 8, max = 2000) String description) {}
  record IncidentChange(@NotBlank String status, @NotNull @Min(0) Integer version,
      @NotBlank @Size(min = 8, max = 2000) String note, String priority,
      UUID assignedId, String diagnosis, String resolution) {}
  record OrderInput(@NotNull UUID equipmentId, @NotBlank String kind,
      UUID incidentId, @NotNull UUID assignedId, @NotNull LocalDate scheduledFor,
      @NotNull @Size(max = 2000) String checklist,
      @NotBlank @Size(min = 8, max = 2000) String reason) {}
  record OrderChange(@NotBlank String status, @NotNull @Min(0) Integer version,
      @NotBlank @Size(min = 8, max = 2000) String note,
      String workDone, String result) {}
  record CostInput(@NotBlank String kind, @NotBlank @Size(max = 160) String concept,
      @NotNull @DecimalMin("0.01") BigDecimal quantity,
      @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
      @NotNull @Min(0) Integer version) {}

  Identity.Account user(Principal p) { return identity.byName(p.getName()); }
  boolean has(Identity.Account a, UUID lab, String... roles) {
    return inventory.admin(a) || a.grants().stream().anyMatch(g -> lab.equals(g.labId())
        && Arrays.asList(roles).contains(g.role()));
  }
  void check(boolean ok) {
    if (!ok) throw new ResponseStatusException(FORBIDDEN, "No tienes permiso para esta operación.");
  }
  void conflict(String message) { throw new ResponseStatusException(CONFLICT, message); }
  void version(Map<String, Object> row, int expected) {
    if (((Number) row.get("version")).intValue() != expected)
      conflict("El registro cambió. Recarga la ficha antes de guardar.");
  }
  String text(String s) { return s == null ? "" : s.strip(); }
  void note(String s) {
    if (text(s).length() < 8) throw new ResponseStatusException(BAD_REQUEST, "Indica un motivo de al menos 8 caracteres.");
  }
  void audit(Principal p, String action, String target, String detail) {
    db.update("INSERT INTO audit_event(actor,action,target,detail) VALUES (?,?,?,?)",
        p.getName(), action, target, detail.substring(0, Math.min(detail.length(), 500)));
  }
  Map<String, Object> row(String table, UUID id) {
    var rows = db.queryForList("SELECT * FROM " + table + " WHERE id=?", id);
    if (rows.isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Registro no encontrado.");
    return rows.get(0);
  }
  UUID uuid(Map<String, Object> row, String key) { return (UUID) row.get(key); }
  String state(Map<String, Object> row) { return (String) row.get("status"); }
  void assignee(UUID id, UUID lab) {
    if (id == null || db.queryForObject("SELECT count(*) FROM app_user u JOIN role_grant g ON g.user_id=u.id"
        + " WHERE u.id=? AND u.active AND NOT u.must_change AND g.lab_id=? AND g.role='TECNICO'",
        Long.class, id, lab) == 0)
      throw new ResponseStatusException(BAD_REQUEST, "Selecciona un técnico activo del laboratorio con clave personal.");
  }
  boolean tech(Identity.Account a, Map<String, Object> record) {
    return inventory.admin(a) || (a.id().equals(record.get("assigned_id"))
        && has(a, uuid(record, "lab_id"), "TECNICO"));
  }

  @GetMapping("/technicians")
  List<Map<String, Object>> technicians(@RequestParam UUID labId, Principal p) {
    check(has(user(p), labId, "ENCARGADO", "TECNICO"));
    return db.queryForList("SELECT DISTINCT u.id,u.display_name FROM app_user u JOIN role_grant g ON g.user_id=u.id"
        + " WHERE u.active AND NOT u.must_change AND g.lab_id=? AND g.role='TECNICO' ORDER BY u.display_name", labId);
  }

  @GetMapping("/service/summary")
  Map<String,Long> summary(Principal p) {
    var a=user(p);
    long incidents=db.queryForObject("SELECT count(*) FROM incident i WHERE i.status NOT IN ('CERRADA','CANCELADA')"
        + " AND (? OR i.reporter_id=? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=? AND g.lab_id=i.lab_id"
        + " AND (g.role='ENCARGADO' OR (g.role='TECNICO' AND i.assigned_id=g.user_id))))",
        Long.class,inventory.admin(a),a.id(),a.id());
    long orders=db.queryForObject("SELECT count(*) FROM maintenance_order o WHERE o.status NOT IN ('VERIFICADA','CANCELADA')"
        + " AND (? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=? AND g.lab_id=o.lab_id"
        + " AND (g.role='ENCARGADO' OR (g.role='TECNICO' AND o.assigned_id=g.user_id))))",
        Long.class,inventory.admin(a),a.id());
    return Map.of("openIncidents",incidents,"activeOrders",orders);
  }

  @GetMapping("/incidents")
  Map<String, Object> incidents(Principal p, @RequestParam(defaultValue = "") String status,
      @RequestParam(required = false) UUID labId, @RequestParam(defaultValue = "0") int page) {
    if (page < 0 || page > 100000 || (!status.isEmpty() && !Set.of("NUEVA","ASIGNADA","EN_ATENCION","EN_ESPERA","RESUELTA","CERRADA","CANCELADA").contains(status)))
      throw new ResponseStatusException(BAD_REQUEST, "Filtro inválido.");
    var a = user(p);
    if (labId != null) check(has(a, labId, "ENCARGADO", "TECNICO", "DOCENTE", "ESTUDIANTE"));
    String where = " WHERE (? OR i.reporter_id=? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=?"
        + " AND g.lab_id=i.lab_id AND (g.role='ENCARGADO' OR (g.role='TECNICO' AND i.assigned_id=g.user_id))))";
    List<Object> args = new ArrayList<>(List.of(inventory.admin(a), a.id(), a.id()));
    if (labId != null) { where += " AND i.lab_id=?"; args.add(labId); }
    if (!status.isEmpty()) { where += " AND i.status=?"; args.add(status); }
    long count = db.queryForObject("SELECT count(*) FROM incident i" + where, Long.class, args.toArray());
    args.add(page * 25);
    var items = db.queryForList("SELECT i.*,e.code AS equipment_code,e.name AS equipment_name"
        + " FROM incident i JOIN equipment e ON e.id=i.equipment_id" + where
        + " ORDER BY i.created_at DESC,i.code DESC LIMIT 25 OFFSET ?", args.toArray());
    return Map.of("items", items, "total", count, "page", page);
  }

  @GetMapping("/incidents/{id}")
  Map<String, Object> incident(@PathVariable UUID id, Principal p) {
    var i = row("incident", id); var a = user(p);
    check(inventory.admin(a) || a.id().equals(i.get("reporter_id"))
        || has(a, uuid(i,"lab_id"), "ENCARGADO") || tech(a,i));
    return Map.of("item", i, "events", db.queryForList(
        "SELECT id,actor,action,note,old_status,new_status,at FROM incident_event WHERE incident_id=? ORDER BY id DESC", id));
  }

  @PostMapping("/incidents")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String, Object> report(@Valid @RequestBody Report x, Principal p) {
    inventory.lock(); var e = inventory.find(x.equipmentId()); var a = user(p);
    check(has(a, e.labId(), "ENCARGADO", "TECNICO", "DOCENTE", "ESTUDIANTE"));
    inventory.activeLab(e.labId());
    if (e.status().equals("BAJA")) conflict("No se reportan incidencias sobre un equipo dado de baja.");
    UUID id = UUID.randomUUID();
    String code = String.format(Locale.ROOT, "INC-%06d", db.queryForObject("SELECT nextval('incident_code_seq')", Long.class));
    db.update("INSERT INTO incident(id,code,equipment_id,lab_id,reporter_id,title,description) VALUES (?,?,?,?,?,?,?)",
        id, code, e.id(), e.labId(), a.id(), x.title().strip(), x.description().strip());
    event(id,p,"REPORTED",null,"NUEVA",x.description());
    audit(p,"INCIDENT_REPORTED",code,x.title());
    return row("incident",id);
  }

  void event(UUID id, Principal p, String action, String before, String after, String note) {
    db.update("INSERT INTO incident_event(incident_id,actor,action,note,old_status,new_status) VALUES (?,?,?,?,?,?)",
        id,p.getName(),action,note,before,after);
  }

  @PostMapping("/incidents/{id}/transition")
  @Transactional
  Map<String, Object> changeIncident(@PathVariable UUID id, @Valid @RequestBody IncidentChange x, Principal p) {
    inventory.lock(); var i = row("incident",id); var a = user(p);
    version(i,x.version()); note(x.note());
    String from = state(i), to = x.status(); UUID lab = uuid(i,"lab_id");
    boolean coordinator = has(a,lab,"ENCARGADO");
    boolean technician = tech(a,i);
    int transitionRole = switch (from + ":" + to) {
      case "NUEVA:ASIGNADA", "RESUELTA:ASIGNADA", "CERRADA:ASIGNADA", "NUEVA:CANCELADA",
          "ASIGNADA:CANCELADA", "NUEVA:RESUELTA", "RESUELTA:CERRADA" -> 1;
      case "ASIGNADA:EN_ATENCION", "EN_ESPERA:EN_ATENCION", "EN_ATENCION:EN_ESPERA",
          "EN_ATENCION:RESUELTA" -> 2;
      default -> 0;
    };
    if (transitionRole == 0) conflict("Transición de incidencia no permitida para este estado.");
    check(transitionRole == 1 ? coordinator : technician);
    String priority = text(x.priority()).isEmpty() ? (String)i.get("priority") : x.priority();
    if (!Set.of("BAJA","MEDIA","ALTA","CRITICA").contains(priority))
      throw new ResponseStatusException(BAD_REQUEST,"Prioridad inválida.");
    UUID assigned = x.assignedId() == null ? uuid(i,"assigned_id") : x.assignedId();
    if (to.equals("ASIGNADA")) assignee(assigned,lab);
    if (to.equals("RESUELTA") && (text(x.diagnosis()).length() < 8 || text(x.resolution()).length() < 8))
      throw new ResponseStatusException(BAD_REQUEST,"Indica diagnóstico y solución de al menos 8 caracteres.");
    if (Set.of("RESUELTA","CANCELADA").contains(to) && db.queryForObject("SELECT count(*) FROM maintenance_order WHERE incident_id=?"
        + " AND status NOT IN ('VERIFICADA','CANCELADA')", Long.class,id) > 0)
      conflict("Verifica o cancela las órdenes vinculadas antes de finalizar la incidencia.");
    db.update("UPDATE incident SET status=?,priority=?,assigned_id=?,diagnosis=?,resolution=?,version=version+1,updated_at=now() WHERE id=?",
        to,priority,assigned,to.equals("RESUELTA")?text(x.diagnosis()):i.get("diagnosis"),
        to.equals("RESUELTA")?text(x.resolution()):i.get("resolution"),id);
    event(id,p,"TRANSITION",from,to,text(x.note()));
    audit(p,"INCIDENT_"+to,(String)i.get("code"),x.note());
    return row("incident",id);
  }

  @GetMapping("/maintenance")
  Map<String,Object> orders(Principal p,@RequestParam(required=false) UUID labId,
      @RequestParam(defaultValue="") String status,@RequestParam(defaultValue="0") int page) {
    if (page<0 || page>100000 || (!status.isEmpty() && !Set.of("PROGRAMADA","EN_EJECUCION","FINALIZADA","VERIFICADA","CANCELADA").contains(status)))
      throw new ResponseStatusException(BAD_REQUEST,"Filtro inválido.");
    var a=user(p); if(labId!=null) check(has(a,labId,"ENCARGADO","TECNICO"));
    String where=" WHERE (? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=? AND g.lab_id=o.lab_id"
        + " AND (g.role='ENCARGADO' OR (g.role='TECNICO' AND o.assigned_id=g.user_id))))";
    List<Object> args=new ArrayList<>(List.of(inventory.admin(a),a.id()));
    if(labId!=null){where+=" AND o.lab_id=?";args.add(labId);}
    if(!status.isEmpty()){where+=" AND o.status=?";args.add(status);}
    long total=db.queryForObject("SELECT count(*) FROM maintenance_order o"+where,Long.class,args.toArray());
    args.add(page*25);
    var items=db.queryForList("SELECT o.*,e.code AS equipment_code,e.name AS equipment_name,"
        + " COALESCE((SELECT sum(c.total) FROM maintenance_cost c WHERE c.order_id=o.id),0) AS total_cost"
        + " FROM maintenance_order o JOIN equipment e ON e.id=o.equipment_id"+where
        + " ORDER BY o.created_at DESC,o.code DESC LIMIT 25 OFFSET ?",args.toArray());
    return Map.of("items",items,"total",total,"page",page);
  }

  @GetMapping("/maintenance/{id}")
  Map<String,Object> order(@PathVariable UUID id,Principal p) {
    var o=row("maintenance_order",id);var a=user(p);
    check(has(a,uuid(o,"lab_id"),"ENCARGADO") || tech(a,o));
    return Map.of("item",o,"costs",db.queryForList("SELECT * FROM maintenance_cost WHERE order_id=? ORDER BY id DESC",id),
        "events",db.queryForList("SELECT * FROM maintenance_event WHERE order_id=? ORDER BY id DESC",id));
  }

  void orderEvent(UUID id,Principal p,String before,String after,String note) {
    db.update("INSERT INTO maintenance_event(order_id,actor,action,note,old_status,new_status) VALUES (?,?,?,?,?,?)",
        id,p.getName(),"TRANSITION",note,before,after);
  }

  @PostMapping("/maintenance")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String,Object> createOrder(@Valid @RequestBody OrderInput x,Principal p) {
    inventory.lock();var e=inventory.find(x.equipmentId());var a=user(p);
    check(has(a,e.labId(),"ENCARGADO"));inventory.activeLab(e.labId());
    if(e.status().equals("BAJA")) conflict("El equipo está dado de baja.");
    if(!Set.of("PREVENTIVA","CORRECTIVA").contains(x.kind()))
      throw new ResponseStatusException(BAD_REQUEST,"Tipo de mantenimiento inválido.");
    if(x.scheduledFor().isBefore(LocalDate.now(ZoneId.of("America/Lima"))))
      throw new ResponseStatusException(BAD_REQUEST,"La fecha programada no puede estar en el pasado.");
    if(x.kind().equals("PREVENTIVA") && x.incidentId()!=null)
      throw new ResponseStatusException(BAD_REQUEST,"Una orden preventiva no se vincula a incidencias.");
    assignee(x.assignedId(),e.labId());
    if(x.incidentId()!=null){var i=row("incident",x.incidentId());
      if(!uuid(i,"equipment_id").equals(e.id()) || Set.of("CERRADA","CANCELADA").contains(state(i)))
        conflict("La incidencia no corresponde a este equipo o ya terminó.");}
    UUID id=UUID.randomUUID();
    String code=String.format(Locale.ROOT,"OT-%06d",db.queryForObject("SELECT nextval('maintenance_code_seq')",Long.class));
    db.update("INSERT INTO maintenance_order(id,code,equipment_id,lab_id,incident_id,assigned_id,kind,scheduled_for,checklist)"
        + " VALUES (?,?,?,?,?,?,?,?,?)",id,code,e.id(),e.labId(),x.incidentId(),x.assignedId(),x.kind(),x.scheduledFor(),text(x.checklist()));
    orderEvent(id,p,null,"PROGRAMADA",text(x.reason()));audit(p,"ORDER_CREATED",code,x.reason());
    return row("maintenance_order",id);
  }

  @PostMapping("/maintenance/{id}/transition")
  @Transactional
  Map<String,Object> changeOrder(@PathVariable UUID id,@Valid @RequestBody OrderChange x,Principal p) {
    inventory.lock();var o=row("maintenance_order",id);var a=user(p);
    version(o,x.version());note(x.note());String from=state(o),to=x.status();
    boolean coordinator=has(a,uuid(o,"lab_id"),"ENCARGADO"),technician=tech(a,o);
    int transitionRole=switch(from+":"+to){
      case "PROGRAMADA:EN_EJECUCION","EN_EJECUCION:FINALIZADA" -> 2;
      case "PROGRAMADA:CANCELADA","EN_EJECUCION:CANCELADA","FINALIZADA:EN_EJECUCION","FINALIZADA:VERIFICADA" -> 1;
      default -> 0;
    };
    if(transitionRole==0) conflict("Transición de orden no permitida para este estado.");
    check(transitionRole==1 ? coordinator : technician);
    if(to.equals("EN_EJECUCION") && o.get("assigned_id")==null)
      conflict("Asigna un técnico a la orden antes de iniciarla.");
    if(to.equals("FINALIZADA") && (text(x.workDone()).length()<8 || text(x.result()).length()<8))
      throw new ResponseStatusException(BAD_REQUEST,"Registra actividades y resultado de al menos 8 caracteres.");
    db.update("UPDATE maintenance_order SET status=?,work_done=?,result=?,version=version+1,updated_at=now() WHERE id=?",
        to,to.equals("FINALIZADA")?text(x.workDone()):o.get("work_done"),
        to.equals("FINALIZADA")?text(x.result()):o.get("result"),id);
    orderEvent(id,p,from,to,text(x.note()));audit(p,"ORDER_"+to,(String)o.get("code"),x.note());
    return row("maintenance_order",id);
  }

  @PostMapping("/maintenance/{id}/costs")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String,Object> cost(@PathVariable UUID id,@Valid @RequestBody CostInput x,Principal p) {
    inventory.lock();var o=row("maintenance_order",id);var a=user(p);
    check(tech(a,o) || has(a,uuid(o,"lab_id"),"ENCARGADO"));version(o,x.version());
    if(Set.of("CANCELADA","VERIFICADA").contains(state(o))) conflict("La orden ya no admite costos.");
    if(!Set.of("REPUESTO","MANO_OBRA","OTRO").contains(x.kind()))
      throw new ResponseStatusException(BAD_REQUEST,"Tipo de costo inválido.");
    if(x.quantity().scale()>2 || x.unitPrice().scale()>2 || x.quantity().precision()>12 || x.unitPrice().precision()>12)
      throw new ResponseStatusException(BAD_REQUEST,"Cantidad y precio admiten hasta dos decimales.");
    db.update("INSERT INTO maintenance_cost(order_id,actor,kind,concept,quantity,unit_price) VALUES (?,?,?,?,?,?)",
        id,p.getName(),x.kind(),x.concept().strip(),x.quantity(),x.unitPrice());
    db.update("UPDATE maintenance_order SET version=version+1,updated_at=now() WHERE id=?",id);
    audit(p,"ORDER_COST",(String)o.get("code"),x.concept());
    return row("maintenance_order",id);
  }
}
