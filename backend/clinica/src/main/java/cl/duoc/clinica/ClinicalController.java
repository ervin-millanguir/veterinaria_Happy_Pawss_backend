package cl.duoc.clinica;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/clinica")
class ClinicalController {
    private final JdbcTemplate db;
    private final Identity identity;
    ClinicalController(JdbcTemplate db,Identity identity){this.db=db;this.identity=identity;}
    private static final String PET="SELECT id,dueno_id AS \"duenoId\",nombre,especie,raza FROM mascotas";
    private static final String VISIT="SELECT id,mascota_id AS \"mascotaId\",autor_id AS \"autorId\",fecha::text AS fecha,diagnostico,medicamentos,vacuna,proxima_vacuna::text AS \"proximaVacuna\" FROM consultas";
    private Identity.Actor actor(String token){return identity.verify(token);}
    private Map<String,Object> pet(int id,Identity.Actor a){
        var rows=db.queryForList(PET+" WHERE id=?",id);
        if(rows.isEmpty())throw new ApiProblem(404,"Mascota no encontrada");
        var p=rows.getFirst();if(!a.staff() && ((Number)p.get("duenoId")).intValue()!=a.id())throw new ApiProblem(404,"Mascota no encontrada");return p;
    }
    private String text(Map<String,Object>b,String key,int min,int max){
        Object v=b.getOrDefault(key,"");if(!(v instanceof String s)||s.trim().length()<min||s.trim().length()>max)throw new ApiProblem(400,"Campo inválido: "+key);return s.trim();
    }
    private int positive(Object v){try{int n=Integer.parseInt(String.valueOf(v));if(n<=0)throw new Exception();return n;}catch(Exception e){throw new ApiProblem(400,"Identificador inválido");}}
    private LocalDate date(String raw){try{return LocalDate.parse(raw);}catch(Exception e){throw new ApiProblem(400,"Fecha inválida");}}
    private LocalDate today(){return LocalDate.now(ZoneId.of("America/Santiago"));}
    private String species(Map<String,Object>b){String s=text(b,"especie",1,30);if(!Set.of("Perro","Gato","Ave","Conejo","Otro").contains(s))throw new ApiProblem(400,"Especie inválida");return s;}
    @GetMapping("/health") Map<String,String> health(){db.queryForObject("SELECT 1",Integer.class);return Map.of("status","ok","servicio","happy-paws-clinica");}
    @GetMapping("/mascotas") Object list(@RequestHeader(value="Authorization",required=false)String token){var a=actor(token);return a.staff()?db.queryForList(PET+" ORDER BY id"):db.queryForList(PET+" WHERE dueno_id=? ORDER BY id",a.id());}
    @GetMapping("/mascotas/{id}") Object detail(@RequestHeader(value="Authorization",required=false)String token,@PathVariable int id){return pet(id,actor(token));}
    // El dueño sólo registra datos básicos. No puede elegir dueño ni escribir datos clínicos.
    @PostMapping("/mis-mascotas") ResponseEntity<?> createOwn(@RequestHeader(value="Authorization",required=false)String token,@RequestBody Map<String,Object>b){
        var a=actor(token);
        if(!a.role().equals("CLIENTE"))throw new ApiProblem(403,"Solo los dueños pueden registrar sus mascotas");
        if(!Set.of("nombre","especie","raza").containsAll(b.keySet()))throw new ApiProblem(400,"Solo se permiten nombre, especie y raza");
        int id=db.queryForObject("INSERT INTO mascotas(dueno_id,nombre,especie,raza) VALUES(?,?,?,?) RETURNING id",Integer.class,a.id(),text(b,"nombre",1,100),species(b),text(b,"raza",0,100));
        return ResponseEntity.status(201).body(pet(id,a));
    }
    @PostMapping("/mascotas") ResponseEntity<?> create(@RequestHeader(value="Authorization",required=false)String token,@RequestBody Map<String,Object>b){
        var a=actor(token);a.requireStaff();int owner=positive(b.get("duenoId"));identity.verifyOwner(token,a,owner);
        int id=db.queryForObject("INSERT INTO mascotas(dueno_id,nombre,especie,raza) VALUES(?,?,?,?) RETURNING id",Integer.class,owner,text(b,"nombre",1,100),species(b),text(b,"raza",0,100));return ResponseEntity.status(201).body(pet(id,a));
    }
    @PutMapping("/mascotas/{id}") Object edit(@RequestHeader(value="Authorization",required=false)String token,@PathVariable int id,@RequestBody Map<String,Object>b){var a=actor(token);a.requireStaff();pet(id,a);db.update("UPDATE mascotas SET nombre=?,especie=?,raza=? WHERE id=?",text(b,"nombre",1,100),species(b),text(b,"raza",0,100),id);return pet(id,a);}
    @GetMapping("/mascotas/{id}/consultas") Object history(@RequestHeader(value="Authorization",required=false)String token,@PathVariable int id){var a=actor(token);pet(id,a);return db.queryForList(VISIT+" WHERE mascota_id=? ORDER BY fecha DESC,id DESC",id);}
    @PostMapping("/mascotas/{id}/consultas") ResponseEntity<?> visit(@RequestHeader(value="Authorization",required=false)String token,@PathVariable int id,@RequestBody Map<String,Object>b){
        var a=actor(token);a.requireStaff();pet(id,a);var day=date(text(b,"fecha",10,10));if(day.isAfter(today()))throw new ApiProblem(400,"La consulta no puede ser futura");String vaccine=text(b,"vacuna",0,200),next=text(b,"proximaVacuna",0,10);LocalDate due=next.isEmpty()?null:date(next);if(due!=null&&(vaccine.isEmpty()||due.isBefore(day)))throw new ApiProblem(400,"Próxima vacuna inválida");
        int visit=db.queryForObject("INSERT INTO consultas(mascota_id,autor_id,fecha,diagnostico,medicamentos,vacuna,proxima_vacuna) VALUES(?,?,?,?,?,?,?) RETURNING id",Integer.class,id,a.id(),day,text(b,"diagnostico",1,2000),text(b,"medicamentos",0,2000),vaccine,due);return ResponseEntity.status(201).body(db.queryForMap(VISIT+" WHERE id=?",visit));
    }
    @GetMapping("/avisos") Object reminders(@RequestHeader(value="Authorization",required=false)String token){
        var a=actor(token);String sql="SELECT m.id AS \"mascotaId\",m.nombre,c.vacuna,c.proxima_vacuna::text AS \"proximaVacuna\" FROM mascotas m JOIN consultas c ON c.mascota_id=m.id WHERE c.proxima_vacuna<=? AND NOT EXISTS (SELECT 1 FROM consultas n WHERE n.mascota_id=c.mascota_id AND lower(n.vacuna)=lower(c.vacuna) AND (n.fecha,n.id)>(c.fecha,c.id))";
        return a.staff()?db.queryForList(sql+" ORDER BY c.proxima_vacuna",today().plusDays(30)):db.queryForList(sql+" AND m.dueno_id=? ORDER BY c.proxima_vacuna",today().plusDays(30),a.id());
    }
    @GetMapping("/reportes") Object report(@RequestHeader(value="Authorization",required=false)String token,@RequestParam String desde,@RequestParam String hasta){var a=actor(token);if(!a.role().equals("ADMIN"))throw new ApiProblem(403,"Solo el administrador puede consultar reportes");var start=date(desde);var end=date(hasta);if(end.isBefore(start))throw new ApiProblem(400,"Rango inválido");return db.queryForList("SELECT fecha::text AS fecha,count(*) AS atenciones FROM consultas WHERE fecha BETWEEN ? AND ? GROUP BY fecha ORDER BY fecha",start,end);}
}
