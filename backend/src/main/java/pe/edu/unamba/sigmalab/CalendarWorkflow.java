package pe.edu.unamba.sigmalab;

import static org.springframework.http.HttpStatus.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/calendar")
public class CalendarWorkflow {
  static final ZoneId LIMA = ZoneId.of("America/Lima");
  final JdbcTemplate db;
  final Identity identity;
  final Inventory inventory;

  CalendarWorkflow(JdbcTemplate db, Identity identity, Inventory inventory) {
    this.db=db; this.identity=identity; this.inventory=inventory;
  }
  record BookingInput(@NotNull UUID labId, @NotBlank @Size(max=160) String activity,
      @NotNull Instant startsAt, @NotNull Instant endsAt,
      @NotNull @Min(1) @Max(1000) Integer attendees,
      @NotNull @Size(max=1000) String notes) {}
  record Decision(@NotBlank String action, @NotNull @Min(0) Integer version,
      @NotBlank @Size(min=8,max=1000) String reason) {}
  record DirectInput(@Valid @NotNull BookingInput booking,
      @NotBlank @Size(min=8,max=1000) String reason) {}
  record BlockInput(@NotNull UUID labId, @NotNull Instant startsAt,
      @NotNull Instant endsAt, @NotBlank @Size(min=8,max=1000) String reason,
      boolean emergency) {}
  record HoursInput(int weekday, @NotNull LocalTime opens, @NotNull LocalTime closes) {}

  Identity.Account user(Principal p) { return identity.byName(p.getName()); }
  boolean role(Identity.Account a, UUID lab, String... roles) {
    return inventory.admin(a) || a.grants().stream().anyMatch(g -> lab.equals(g.labId())
        && Arrays.asList(roles).contains(g.role()));
  }
  void require(boolean ok) {
    if(!ok) throw new ResponseStatusException(FORBIDDEN,"No tienes permiso para esta operación.");
  }
  void bad(String message) { throw new ResponseStatusException(BAD_REQUEST,message); }
  void conflict(String message) { throw new ResponseStatusException(CONFLICT,message); }
  UUID uid(Map<String,Object> row,String key) { return (UUID)row.get(key); }
  Map<String,Object> booking(UUID id) {
    var rows=db.queryForList("SELECT * FROM reservation WHERE id=?",id);
    if(rows.isEmpty()) throw new ResponseStatusException(NOT_FOUND,"Reserva no encontrada.");
    return rows.get(0);
  }
  Map<String,Object> block(UUID id) {
    var rows=db.queryForList("SELECT * FROM calendar_block WHERE id=?",id);
    if(rows.isEmpty()) throw new ResponseStatusException(NOT_FOUND,"Bloqueo no encontrado.");
    return rows.get(0);
  }
  void audit(Principal p,String action,String target,String detail) {
    db.update("INSERT INTO audit_event(actor,action,target,detail) VALUES (?,?,?,?)",
        p.getName(),action,target,detail.substring(0,Math.min(detail.length(),500)));
  }
  void event(UUID id,Principal p,String before,String after,String reason) {
    db.update("INSERT INTO reservation_event(reservation_id,actor,old_status,new_status,reason) VALUES (?,?,?,?,?)",
        id,p.getName(),before,after,reason);
  }
  void validSlot(UUID lab, Instant start, Instant end, int attendees) {
    inventory.activeLab(lab);
    if(start==null || end==null || !start.isBefore(end) || !start.isAfter(Instant.now()))
      bad("La reserva debe comenzar en el futuro y terminar después de empezar.");
    var from=start.atZone(LIMA); var until=end.atZone(LIMA);
    if(!from.toLocalDate().equals(until.toLocalDate()) || Duration.between(start,end).compareTo(Duration.ofHours(12))>0)
      bad("La reserva debe comenzar y terminar el mismo día y durar hasta 12 horas.");
    Integer capacity=db.queryForObject("SELECT capacity FROM lab WHERE id=?",Integer.class,lab);
    if(capacity==null || capacity<1 || attendees<1 || attendees>capacity)
      bad("Define la capacidad del laboratorio y no excedas su aforo.");
    int day=from.getDayOfWeek().getValue();
    var hours=db.queryForList("SELECT opens,closes FROM lab_hours WHERE lab_id=? AND weekday=?",lab,day);
    if(hours.isEmpty()) bad("El laboratorio no tiene horario configurado para ese día.");
    var h=hours.get(0);
    LocalTime open=((java.sql.Time)h.get("opens")).toLocalTime();
    LocalTime close=((java.sql.Time)h.get("closes")).toLocalTime();
    if(from.toLocalTime().isBefore(open) || until.toLocalTime().isAfter(close))
      bad("La reserva está fuera del horario configurado.");
  }
  boolean overlap(UUID lab,Instant start,Instant end) {
    return db.queryForObject("SELECT count(*) FROM calendar_occupancy WHERE lab_id=? AND active"
        + " AND starts_at<? AND ends_at>?",Long.class,lab,java.sql.Timestamp.from(end),java.sql.Timestamp.from(start))>0;
  }
  void occupy(UUID lab,Instant start,Instant end,UUID reservation,UUID block) {
    if(overlap(lab,start,end)) conflict("El laboratorio ya está ocupado en ese horario.");
    try {
      db.update("INSERT INTO calendar_occupancy(id,lab_id,reservation_id,block_id,starts_at,ends_at) VALUES (?,?,?,?,?,?)",
          UUID.randomUUID(),lab,reservation,block,java.sql.Timestamp.from(start),java.sql.Timestamp.from(end));
    } catch(DataIntegrityViolationException e) {
      conflict("El horario fue ocupado por otra operación. Recarga la agenda.");
    }
  }

  @GetMapping("/hours")
  List<Map<String,Object>> hours(@RequestParam UUID labId,Principal p) {
    require(role(user(p),labId,"ENCARGADO","TECNICO","DOCENTE","ESTUDIANTE"));
    return db.queryForList("SELECT weekday,opens,closes FROM lab_hours WHERE lab_id=? ORDER BY weekday",labId);
  }
  @PutMapping("/hours/{labId}")
  @Transactional
  List<Map<String,Object>> setHours(@PathVariable UUID labId,@RequestBody List<HoursInput> values,Principal p) {
    inventory.lock();require(role(user(p),labId,"ENCARGADO"));inventory.activeLab(labId);
    if(values==null || values.size()>7) bad("Envía hasta siete días de horario.");
    if(db.queryForObject("SELECT count(*) FROM reservation WHERE lab_id=? AND status='APROBADA'"
        + " AND starts_at>now()",Long.class,labId)>0)
      conflict("Cancela o concluye las reservas aprobadas antes de cambiar el horario.");
    Set<Integer> days=new HashSet<>();
    for(var h:values) if(h==null || h.weekday()<1 || h.weekday()>7 || !days.add(h.weekday())
        || h.opens()==null || h.closes()==null || !h.opens().isBefore(h.closes()))
      bad("Cada día debe tener un horario válido y único.");
    db.update("DELETE FROM lab_hours WHERE lab_id=?",labId);
    for(var h:values) db.update("INSERT INTO lab_hours(lab_id,weekday,opens,closes) VALUES (?,?,?,?)",
        labId,h.weekday(),java.sql.Time.valueOf(h.opens()),java.sql.Time.valueOf(h.closes()));
    audit(p,"LAB_HOURS",labId.toString(),"Horario operativo actualizado");
    return hours(labId,p);
  }

  @GetMapping("/reservations")
  Map<String,Object> list(Principal p,@RequestParam(required=false) UUID labId,
      @RequestParam(defaultValue="0") int page) {
    if(page<0 || page>100000) bad("Página inválida.");
    var a=user(p);
    if(labId!=null) require(role(a,labId,"ENCARGADO","TECNICO","DOCENTE","ESTUDIANTE"));
    String where=" WHERE (? OR r.requester_id=? OR (r.status='APROBADA' AND EXISTS(SELECT 1 FROM role_grant g"
        + " WHERE g.user_id=? AND g.lab_id=r.lab_id)) OR EXISTS(SELECT 1 FROM role_grant g"
        + " WHERE g.user_id=? AND g.lab_id=r.lab_id AND g.role='ENCARGADO'))";
    List<Object> args=new ArrayList<>(List.of(inventory.admin(a),a.id(),a.id(),a.id()));
    if(labId!=null){where+=" AND r.lab_id=?";args.add(labId);}
    long total=db.queryForObject("SELECT count(*) FROM reservation r"+where,Long.class,args.toArray());
    List<Object> data=new ArrayList<>(List.of(inventory.admin(a),a.id(),a.id(),inventory.admin(a),a.id(),a.id()));
    data.addAll(args);data.add(page*25);
    var rows=db.queryForList("SELECT r.id,r.code,r.lab_id,r.activity,r.starts_at,r.ends_at,r.attendees,r.status,"
        + " CASE WHEN (? OR r.requester_id=? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=?"
        + " AND g.lab_id=r.lab_id AND g.role='ENCARGADO')) THEN r.notes ELSE '' END AS notes,"
        + " CASE WHEN (? OR r.requester_id=? OR EXISTS(SELECT 1 FROM role_grant g WHERE g.user_id=?"
        + " AND g.lab_id=r.lab_id AND g.role='ENCARGADO')) THEN r.requester_id ELSE NULL END AS requester_id,"
        + " r.version FROM reservation r"+where
        + " ORDER BY r.starts_at DESC,r.code DESC LIMIT 25 OFFSET ?",data.toArray());
    return Map.of("items",rows,"total",total,"page",page);
  }

  @GetMapping("/summary")
  Map<String,Long> summary(Principal p) {
    var a=user(p);
    long pending=db.queryForObject("SELECT count(*) FROM reservation r WHERE r.status='SOLICITADA'"
        + " AND (? OR r.requester_id=? OR EXISTS(SELECT 1 FROM role_grant g"
        + " WHERE g.user_id=? AND g.lab_id=r.lab_id AND g.role='ENCARGADO'))",
        Long.class,inventory.admin(a),a.id(),a.id());
    long upcoming=db.queryForObject("SELECT count(*) FROM reservation r WHERE r.status='APROBADA'"
        + " AND r.starts_at>now() AND (? OR EXISTS(SELECT 1 FROM role_grant g"
        + " WHERE g.user_id=? AND g.lab_id=r.lab_id))",Long.class,inventory.admin(a),a.id());
    return Map.of("pending",pending,"upcoming",upcoming);
  }

  @GetMapping("/reservations/{id}")
  Map<String,Object> detail(@PathVariable UUID id,Principal p) {
    var r=booking(id);var a=user(p);
    require(inventory.admin(a)||a.id().equals(uid(r,"requester_id"))||role(a,uid(r,"lab_id"),"ENCARGADO"));
    return Map.of("item",r,"events",db.queryForList("SELECT * FROM reservation_event WHERE reservation_id=? ORDER BY id DESC",id));
  }

  Map<String,Object> create(BookingInput x,Principal p,boolean direct,String reason) {
    inventory.lock();var a=user(p);
    require(direct ? role(a,x.labId(),"ENCARGADO") : role(a,x.labId(),"ENCARGADO","DOCENTE"));
    validSlot(x.labId(),x.startsAt(),x.endsAt(),x.attendees());
    UUID id=UUID.randomUUID();String code=String.format(Locale.ROOT,"RES-%06d",
        db.queryForObject("SELECT nextval('reservation_code_seq')",Long.class));
    String status=direct?"APROBADA":"SOLICITADA";
    db.update("INSERT INTO reservation(id,code,lab_id,requester_id,activity,notes,starts_at,ends_at,attendees,status,decided_by,decision_reason)"
        + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",id,code,x.labId(),a.id(),x.activity().strip(),x.notes().strip(),
        java.sql.Timestamp.from(x.startsAt()),java.sql.Timestamp.from(x.endsAt()),x.attendees(),status,
        direct?a.id():null,direct?reason:"");
    if(direct) occupy(x.labId(),x.startsAt(),x.endsAt(),id,null);
    event(id,p,null,status,direct?reason:"Solicitud registrada");audit(p,direct?"RESERVATION_DIRECT":"RESERVATION_REQUESTED",code,x.activity());
    return booking(id);
  }

  @PostMapping("/reservations")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String,Object> request(@Valid @RequestBody BookingInput x,Principal p) {return create(x,p,false,"");}

  @PostMapping("/reservations/direct")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String,Object> direct(@Valid @RequestBody DirectInput x,Principal p) {
    return create(x.booking(),p,true,x.reason().strip());
  }

  @PostMapping("/reservations/{id}/decision")
  @Transactional
  Map<String,Object> decide(@PathVariable UUID id,@Valid @RequestBody Decision x,Principal p) {
    inventory.lock();var r=booking(id);var a=user(p);UUID lab=uid(r,"lab_id");
    if(((Number)r.get("version")).intValue()!=x.version()) conflict("La reserva cambió. Recarga la ficha.");
    String from=(String)r.get("status"),to=x.action();
    if(!Set.of("APROBADA","RECHAZADA","CANCELADA").contains(to)) bad("Acción inválida.");
    boolean coordinator=role(a,lab,"ENCARGADO");
    if(to.equals("CANCELADA")) {
      require(coordinator||a.id().equals(uid(r,"requester_id")));
      if(!Set.of("SOLICITADA","APROBADA").contains(from)) conflict("Esta reserva ya terminó.");
    } else {
      require(coordinator);
      if(!from.equals("SOLICITADA")) conflict("Solo se deciden solicitudes pendientes.");
      if(to.equals("APROBADA") && a.id().equals(uid(r,"requester_id")))
        conflict("No puedes aprobar tu propia solicitud. Usa una reserva operativa directa con motivo.");
    }
    Instant start=((java.sql.Timestamp)r.get("starts_at")).toInstant();
    Instant end=((java.sql.Timestamp)r.get("ends_at")).toInstant();
    if(!to.equals("RECHAZADA") && !start.isAfter(Instant.now())) conflict("No se cambia una reserva cuyo periodo ya comenzó.");
    if(to.equals("APROBADA")) {
      validSlot(lab,start,end,((Number)r.get("attendees")).intValue());
      occupy(lab,start,end,id,null);
    }
    if(to.equals("CANCELADA") && from.equals("APROBADA"))
      db.update("UPDATE calendar_occupancy SET active=false WHERE reservation_id=?",id);
    db.update("UPDATE reservation SET status=?,decided_by=?,decision_reason=?,version=version+1,updated_at=now() WHERE id=?",
        to,a.id(),x.reason().strip(),id);
    event(id,p,from,to,x.reason().strip());audit(p,"RESERVATION_"+to,(String)r.get("code"),x.reason());
    return booking(id);
  }

  @GetMapping("/blocks")
  List<Map<String,Object>> blocks(@RequestParam UUID labId,Principal p) {
    require(role(user(p),labId,"ENCARGADO","TECNICO","DOCENTE","ESTUDIANTE"));
    return db.queryForList("SELECT id,lab_id,starts_at,ends_at,active,version FROM calendar_block"
        + " WHERE lab_id=? AND active AND ends_at>now() ORDER BY starts_at LIMIT 100",labId);
  }

  @PostMapping("/blocks")
  @ResponseStatus(CREATED)
  @Transactional
  Map<String,Object> createBlock(@Valid @RequestBody BlockInput x,Principal p) {
    inventory.lock();var a=user(p);require(role(a,x.labId(),"ENCARGADO"));
    inventory.activeLab(x.labId());
    if(x.startsAt()==null||x.endsAt()==null||!x.startsAt().isBefore(x.endsAt())||!x.startsAt().isAfter(Instant.now()))
      bad("El bloqueo debe empezar en el futuro y terminar después de empezar.");
    if(x.emergency()) {
      var affected=db.queryForList("SELECT r.id,r.code FROM reservation r JOIN calendar_occupancy o ON o.reservation_id=r.id"
          + " WHERE o.lab_id=? AND o.active AND r.status='APROBADA' AND r.starts_at>now()"
          + " AND o.starts_at<? AND o.ends_at>?",
          x.labId(),java.sql.Timestamp.from(x.endsAt()),java.sql.Timestamp.from(x.startsAt()));
      for(var r:affected){UUID id=uid(r,"id");
        db.update("UPDATE calendar_occupancy SET active=false WHERE reservation_id=?",id);
        db.update("UPDATE reservation SET status='CANCELADA',version=version+1,decided_by=?,decision_reason=?,updated_at=now() WHERE id=?",
            a.id(),"Bloqueo urgente: "+x.reason().strip(),id);
        event(id,p,"APROBADA","CANCELADA","Bloqueo urgente: "+x.reason().strip());
        audit(p,"RESERVATION_CANCELADA",(String)r.get("code"),x.reason());
      }
    }
    UUID id=UUID.randomUUID();
    db.update("INSERT INTO calendar_block(id,lab_id,starts_at,ends_at,reason,actor) VALUES (?,?,?,?,?,?)",
        id,x.labId(),java.sql.Timestamp.from(x.startsAt()),java.sql.Timestamp.from(x.endsAt()),x.reason().strip(),p.getName());
    occupy(x.labId(),x.startsAt(),x.endsAt(),null,id);
    audit(p,"CALENDAR_BLOCK",id.toString(),x.reason());
    return block(id);
  }

  @PostMapping("/blocks/{id}/cancel")
  @Transactional
  Map<String,Object> cancelBlock(@PathVariable UUID id,@Valid @RequestBody Decision x,Principal p) {
    inventory.lock();var b=block(id);require(role(user(p),uid(b,"lab_id"),"ENCARGADO"));
    if(!"CANCELADA".equals(x.action())) bad("Acción inválida.");
    if(((Number)b.get("version")).intValue()!=x.version()) conflict("El bloqueo cambió.");
    if(!Boolean.TRUE.equals(b.get("active")) || !((java.sql.Timestamp)b.get("starts_at")).toInstant().isAfter(Instant.now()))
      conflict("No se puede cancelar un bloqueo que ya comenzó o terminó.");
    db.update("UPDATE calendar_occupancy SET active=false WHERE block_id=?",id);
    db.update("UPDATE calendar_block SET active=false,version=version+1 WHERE id=?",id);
    audit(p,"CALENDAR_UNBLOCK",id.toString(),x.reason());return block(id);
  }
}
