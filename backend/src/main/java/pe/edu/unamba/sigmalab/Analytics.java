package pe.edu.unamba.sigmalab;

import static org.springframework.http.HttpStatus.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/reports")
public class Analytics {
  static final ZoneId LIMA=ZoneId.of("America/Lima");
  final JdbcTemplate db;final Identity identity;final Inventory inventory;
  Analytics(JdbcTemplate db,Identity identity,Inventory inventory) {
    this.db=db;this.identity=identity;this.inventory=inventory;
  }
  record Period(UUID lab,Instant from,Instant until,LocalDate first,LocalDate last) {}
  Period period(UUID labId,LocalDate from,LocalDate to,Principal p) {
    if(labId==null||from==null||to==null||from.isAfter(to)||to.isAfter(LocalDate.now(LIMA))
        || from.isBefore(to.minusDays(365)))
      throw new ResponseStatusException(BAD_REQUEST,"Selecciona laboratorio y un periodo pasado de hasta 366 días.");
    var a=identity.byName(p.getName());
    if(!inventory.admin(a)&&a.grants().stream().noneMatch(g->labId.equals(g.labId())&&g.role().equals("ENCARGADO")))
      throw new ResponseStatusException(FORBIDDEN,"Solo el encargado puede ver estos indicadores.");
    if(db.queryForObject("SELECT count(*) FROM lab WHERE id=?",Long.class,labId)==0)
      throw new ResponseStatusException(NOT_FOUND,"Laboratorio no encontrado.");
    return new Period(labId,from.atStartOfDay(LIMA).toInstant(),to.plusDays(1).atStartOfDay(LIMA).toInstant(),from,to);
  }
  Timestamp from(Period p){return Timestamp.from(p.from());}
  Timestamp until(Period p){return Timestamp.from(p.until());}
  long count(String query,Object...args){return db.queryForObject(query,Long.class,args);}
  BigDecimal amount(String query,Object...args){
    var x=db.queryForObject(query,BigDecimal.class,args);
    return x==null?BigDecimal.ZERO:x.setScale(2,RoundingMode.HALF_UP);
  }

  @GetMapping("/summary")
  Map<String,Object> summary(@RequestParam UUID labId,@RequestParam LocalDate from,
      @RequestParam LocalDate to,Principal principal) {
    var p=period(labId,from,to,principal);var result=new LinkedHashMap<String,Object>();
    result.put("labId",labId);result.put("from",from);result.put("to",to);
    result.put("cutoff",Instant.now());result.put("zone","America/Lima");
    long created=count("SELECT count(*) FROM incident WHERE lab_id=? AND created_at>=? AND created_at<?",
        labId,from(p),until(p));
    long attended=count("SELECT count(*) FROM incident i WHERE i.lab_id=? AND i.created_at>=? AND i.created_at<?"
        + " AND EXISTS(SELECT 1 FROM incident_event ev WHERE ev.incident_id=i.id AND ev.new_status='EN_ATENCION')",
        labId,from(p),until(p));
    long resolved=count("SELECT count(*) FROM incident WHERE lab_id=? AND created_at>=? AND created_at<?"
        + " AND status IN ('RESUELTA','CERRADA')",labId,from(p),until(p));
    long closed=count("SELECT count(*) FROM incident i WHERE i.lab_id=? AND i.status='CERRADA'"
        + " AND EXISTS(SELECT 1 FROM incident_event e WHERE e.incident_id=i.id AND e.new_status='CERRADA'"
        + " AND e.at>=? AND e.at<?)",labId,from(p),until(p));
    long complete=count("SELECT count(*) FROM incident i WHERE i.lab_id=? AND i.status='CERRADA'"
        + " AND EXISTS(SELECT 1 FROM incident_event e WHERE e.incident_id=i.id AND e.new_status='CERRADA'"
        + " AND e.at>=? AND e.at<?) AND length(i.diagnosis)>=8"
        + " AND length(i.resolution)>=8 AND EXISTS(SELECT 1 FROM incident_event e WHERE e.incident_id=i.id"
        + " AND e.new_status='ASIGNADA') AND EXISTS(SELECT 1 FROM incident_event e WHERE e.incident_id=i.id"
        + " AND e.new_status='EN_ATENCION')",labId,from(p),until(p));
    BigDecimal response=amount("SELECT avg(extract(epoch from (e.first_at-i.created_at))/3600)"
        + " FROM incident i JOIN LATERAL (SELECT min(at) first_at FROM incident_event"
        + " WHERE incident_id=i.id AND new_status='EN_ATENCION') e ON e.first_at IS NOT NULL"
        + " WHERE i.lab_id=? AND i.created_at>=? AND i.created_at<?",labId,from(p),until(p));
    BigDecimal resolution=amount("SELECT avg(extract(epoch from (e.last_at-i.created_at))/3600)"
        + " FROM incident i JOIN LATERAL (SELECT max(at) last_at FROM incident_event"
        + " WHERE incident_id=i.id AND new_status='RESUELTA') e ON e.last_at IS NOT NULL"
        + " WHERE i.lab_id=? AND i.created_at>=? AND i.created_at<? AND i.status IN ('RESUELTA','CERRADA')",
        labId,from(p),until(p));
    result.put("incidentsCreated",created);result.put("incidentsAttended",attended);
    result.put("incidentsResolved",resolved);result.put("incidentsClosed",closed);
    result.put("firstAttentionHours",attended==0?null:response);
    result.put("resolutionHours",resolved==0?null:resolution);
    result.put("completeFollowupPercent",closed==0?null:BigDecimal.valueOf(complete*100)
        .divide(BigDecimal.valueOf(closed),2,RoundingMode.HALF_UP));
    long verified=count("SELECT count(*) FROM maintenance_order o WHERE o.lab_id=? AND o.status='VERIFICADA'"
        + " AND EXISTS(SELECT 1 FROM maintenance_event e WHERE e.order_id=o.id AND e.new_status='FINALIZADA'"
        + " AND e.at>=? AND e.at<?)",labId,from(p),until(p));
    BigDecimal cost=amount("SELECT coalesce(sum(c.total),0) FROM maintenance_order o"
        + " JOIN maintenance_cost c ON c.order_id=o.id WHERE o.lab_id=? AND o.status='VERIFICADA'"
        + " AND EXISTS(SELECT 1 FROM maintenance_event e WHERE e.order_id=o.id AND e.new_status='FINALIZADA'"
        + " AND e.at>=? AND e.at<?)",labId,from(p),until(p));
    result.put("verifiedOrders",verified);result.put("verifiedCostPen",cost);
    long approved=count("SELECT count(*) FROM reservation WHERE lab_id=? AND status='APROBADA'"
        + " AND starts_at>=? AND starts_at<?",labId,from(p),until(p));
    BigDecimal bookedHours=amount("SELECT coalesce(sum(extract(epoch from (ends_at-starts_at))/3600),0)"
        + " FROM reservation WHERE lab_id=? AND status='APROBADA' AND starts_at>=? AND starts_at<?",
        labId,from(p),until(p));
    result.put("approvedReservations",approved);result.put("plannedHours",bookedHours);
    result.put("topFailures",db.queryForList("SELECT e.code,e.name,count(*) AS total FROM incident i"
        + " JOIN equipment e ON e.id=i.equipment_id WHERE i.lab_id=? AND i.created_at>=? AND i.created_at<?"
        + " AND i.status<>'CANCELADA' GROUP BY e.id,e.code,e.name ORDER BY total DESC,e.code LIMIT 5",
        labId,from(p),until(p)));
    result.put("monthlyIncidents",db.queryForList("SELECT to_char(date_trunc('month',i.created_at AT TIME ZONE 'America/Lima'),'YYYY-MM') AS month,"
        + " count(*) AS total FROM incident i WHERE i.lab_id=? AND i.created_at>=? AND i.created_at<?"
        + " GROUP BY 1 ORDER BY 1",labId,from(p),until(p)));
    return result;
  }

  String csvField(String value) {
    if(value==null) value="";
    value=value.replace("\r"," ").replace("\n"," ");
    String first=value.stripLeading();
    if(!first.isEmpty()&&"=+-@\t".indexOf(first.charAt(0))>=0) value="'"+value;
    return "\""+value.replace("\"","\"\"")+"\"";
  }
  @GetMapping(value="/equipment.csv",produces="text/csv;charset=UTF-8")
  ResponseEntity<byte[]> csv(@RequestParam UUID labId,@RequestParam LocalDate from,
      @RequestParam LocalDate to,Principal principal) {
    var p=period(labId,from,to,principal);
    var rows=db.queryForList("SELECT e.code,e.name,e.status,"
        + " (SELECT count(*) FROM incident i WHERE i.equipment_id=e.id AND i.created_at>=?"
        + " AND i.created_at<? AND i.status<>'CANCELADA') AS incidents,"
        + " (SELECT count(*) FROM maintenance_order o WHERE o.equipment_id=e.id"
        + " AND o.kind='PREVENTIVA' AND o.status='VERIFICADA' AND o.created_at>=? AND o.created_at<?) AS preventive"
        + " FROM equipment e WHERE e.lab_id=? ORDER BY e.code LIMIT 5000",
        from(p),until(p),from(p),until(p),labId);
    StringBuilder csv=new StringBuilder("\uFEFFCodigo,Equipo,Estado,Incidencias,Preventivos verificados\r\n");
    for(var r:rows){csv.append(csvField((String)r.get("code"))).append(',')
        .append(csvField((String)r.get("name"))).append(',')
        .append(csvField((String)r.get("status"))).append(',')
        .append(((Number)r.get("incidents")).longValue()).append(',')
        .append(((Number)r.get("preventive")).longValue()).append("\r\n");}
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
        "attachment; filename=SIGMALAB_equipos_"+from+"_"+to+".csv")
        .body(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }
}
