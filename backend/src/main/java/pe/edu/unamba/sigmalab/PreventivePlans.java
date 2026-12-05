package pe.edu.unamba.sigmalab;

import static org.springframework.http.HttpStatus.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/preventive-plans")
public class PreventivePlans {
  static final Logger log = LoggerFactory.getLogger(PreventivePlans.class);
  static final ZoneId LIMA = ZoneId.of("America/Lima");
  final JdbcTemplate db;
  final ServiceWorkflow service;
  final Inventory inventory;
  final TransactionTemplate transactions;

  PreventivePlans(JdbcTemplate db, ServiceWorkflow service, Inventory inventory, PlatformTransactionManager manager) {
    this.db = db; this.service = service; this.inventory = inventory;
    this.transactions = new TransactionTemplate(manager);
  }

  record Input(@NotNull UUID equipmentId, @NotNull UUID assignedId,
      @NotNull @Min(7) @Max(365) Integer intervalDays,
      @NotNull LocalDate nextDue, @NotBlank @Size(max=2000) String checklist) {}
  record Change(@NotNull UUID assignedId, @NotNull @Min(7) @Max(365) Integer intervalDays,
      @NotNull LocalDate nextDue, @NotBlank @Size(max=2000) String checklist,
      boolean active, @NotNull @Min(0) Integer version) {}

  Map<String,Object> plan(UUID id) {
    var rows=db.queryForList("SELECT * FROM preventive_plan WHERE id=?",id);
    if(rows.isEmpty())throw new ResponseStatusException(NOT_FOUND,"Plan no encontrado.");
    return rows.get(0);
  }
  void validDate(LocalDate day) {
    if(day.isBefore(LocalDate.now(LIMA)))
      throw new ResponseStatusException(BAD_REQUEST,"La próxima fecha no puede estar en el pasado.");
  }
  void allowed(Principal p,UUID lab) { service.check(service.has(service.user(p),lab,"ENCARGADO")); }

  @GetMapping
  Map<String,Object> list(Principal p,@RequestParam(required=false) UUID labId,
      @RequestParam(defaultValue="0") int page) {
    if(page<0||page>100000)throw new ResponseStatusException(BAD_REQUEST,"Página inválida.");
    var a=service.user(p);
    if(labId!=null)allowed(p,labId);
    String where=" WHERE (? OR EXISTS (SELECT 1 FROM role_grant g WHERE g.user_id=? AND g.lab_id=p.lab_id AND g.role='ENCARGADO'))";
    List<Object> args=new ArrayList<>(List.of(inventory.admin(a),a.id()));
    if(labId!=null){where+=" AND p.lab_id=?";args.add(labId);}
    long total=db.queryForObject("SELECT count(*) FROM preventive_plan p"+where,Long.class,args.toArray());
    args.add(page*25);
    var items=db.queryForList("SELECT p.*,e.code AS equipment_code,e.name AS equipment_name,u.display_name AS technician_name"
        + " FROM preventive_plan p JOIN equipment e ON e.id=p.equipment_id JOIN app_user u ON u.id=p.assigned_id"
        + where+" ORDER BY p.active DESC,p.next_due,p.id LIMIT 25 OFFSET ?",args.toArray());
    return Map.of("items",items,"total",total,"page",page);
  }

  @PostMapping
  @ResponseStatus(CREATED)
  @Transactional
  Map<String,Object> create(@Valid @RequestBody Input x,Principal p) {
    inventory.lock();var e=inventory.find(x.equipmentId());allowed(p,e.labId());inventory.activeLab(e.labId());
    if(e.status().equals("BAJA"))throw new ResponseStatusException(CONFLICT,"El equipo está dado de baja.");
    validDate(x.nextDue());service.assignee(x.assignedId(),e.labId());
    UUID id=UUID.randomUUID();
    db.update("INSERT INTO preventive_plan(id,equipment_id,lab_id,assigned_id,interval_days,next_due,checklist)"
        + " VALUES (?,?,?,?,?,?,?)",id,e.id(),e.labId(),x.assignedId(),x.intervalDays(),x.nextDue(),x.checklist().strip());
    service.audit(p,"PLAN_CREATED",id.toString(),"Plan preventivo para "+e.code());
    return plan(id);
  }

  @PutMapping("/{id}")
  @Transactional
  Map<String,Object> change(@PathVariable UUID id,@Valid @RequestBody Change x,Principal p) {
    inventory.lock();var old=plan(id);UUID lab=(UUID)old.get("lab_id");allowed(p,lab);
    service.version(old,x.version());
    if(x.active())validDate(x.nextDue());
    if(x.active() && db.queryForObject("SELECT count(*) FROM maintenance_order WHERE plan_id=? AND plan_due=?",
        Long.class,id,x.nextDue())>0)
      throw new ResponseStatusException(CONFLICT,"Ya existe una orden para esa fecha del plan.");
    service.assignee(x.assignedId(),lab);
    db.update("UPDATE preventive_plan SET assigned_id=?,interval_days=?,next_due=?,checklist=?,active=?,"
        + " version=version+1,updated_at=now() WHERE id=?",x.assignedId(),x.intervalDays(),x.nextDue(),
        x.checklist().strip(),x.active(),id);
    service.audit(p,"PLAN_UPDATED",id.toString(),x.active()?"Plan actualizado":"Plan pausado");
    return plan(id);
  }

  // The same database lock serializes manual and scheduled generation across application instances.
  @PostMapping("/{id}/generate")
  @Transactional
  Map<String,Object> generate(@PathVariable UUID id,Principal p) {
    inventory.lock();var x=plan(id);allowed(p,(UUID)x.get("lab_id"));
    UUID orderId=createDue(x,p.getName());
    if(orderId==null)throw new ResponseStatusException(CONFLICT,"El plan no está vencido o necesita atención.");
    return service.row("maintenance_order",orderId);
  }

  UUID createDue(Map<String,Object> x,String actor) {
    LocalDate today=LocalDate.now(LIMA),due=((java.sql.Date)x.get("next_due")).toLocalDate();
    if(!Boolean.TRUE.equals(x.get("active"))||due.isAfter(today))return null;
    UUID id=(UUID)x.get("id"),equipment=(UUID)x.get("equipment_id"),assigned=(UUID)x.get("assigned_id");
    var valid=db.queryForObject("SELECT count(*) FROM equipment e JOIN lab l ON l.id=e.lab_id"
        + " JOIN app_user u ON u.id=? JOIN role_grant g ON g.user_id=u.id AND g.lab_id=l.id AND g.role='TECNICO'"
        + " WHERE e.id=? AND e.lab_id=? AND e.status<>'BAJA' AND l.active AND u.active AND NOT u.must_change",
        Long.class,assigned,equipment,x.get("lab_id"));
    if(valid==0)return null;
    if(db.queryForObject("SELECT count(*) FROM maintenance_order WHERE plan_id=? AND plan_due=?",Long.class,id,due)>0)
      return null;
    UUID order=UUID.randomUUID();
    String code=String.format(Locale.ROOT,"OT-%06d",db.queryForObject("SELECT nextval('maintenance_code_seq')",Long.class));
    db.update("INSERT INTO maintenance_order(id,code,equipment_id,lab_id,assigned_id,kind,scheduled_for,checklist,plan_id,plan_due)"
        + " VALUES (?,?,?,?,?,'PREVENTIVA',?,?,?,?)",order,code,equipment,x.get("lab_id"),assigned,today,x.get("checklist"),id,due);
    LocalDate next=due.plusDays(((long)java.time.temporal.ChronoUnit.DAYS.between(due,today)
        / ((Number)x.get("interval_days")).intValue()+1)*((Number)x.get("interval_days")).intValue());
    db.update("UPDATE preventive_plan SET next_due=?,version=version+1,updated_at=now() WHERE id=?",next,id);
    db.update("INSERT INTO maintenance_event(order_id,actor,action,note,old_status,new_status)"
        + " VALUES (?,?, 'CREATED', ?,NULL,'PROGRAMADA')",order,actor,"Generada por plan. Vencimiento: "+due);
    db.update("INSERT INTO audit_event(actor,action,target,detail) VALUES (?,?,?,?)",
        actor,"PLAN_ORDER_CREATED",code,"Plan "+id+"; vencimiento "+due);
    return order;
  }

  @Scheduled(cron="0 10 0 * * *",zone="America/Lima")
  public void scheduled() {
    var due=db.queryForList("SELECT id FROM preventive_plan WHERE active AND next_due<=? ORDER BY next_due,id",LocalDate.now(LIMA));
    for(var x:due) {
      try { transactions.executeWithoutResult(s -> {
        inventory.lock();
        var plan=plan((UUID)x.get("id"));
        createDue(plan,"sistema");
      }); }
      catch(Exception e) { log.error("No se pudo generar orden del plan {}",x.get("id"),e); }
    }
  }
}
