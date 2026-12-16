package cl.duoc.backend.service;
import org.springframework.stereotype.Service;
import cl.duoc.backend.repository.Store;
import cl.duoc.backend.exception.ApiError;
import java.util.*;
import java.time.*;
import static cl.duoc.backend.service.Validation.*;
@Service
public class AppointmentService {
    final Store db;
    final OwnedPetClient pets;
    public AppointmentService(Store db, OwnedPetClient pets){this.db=db;this.pets=pets;}
    static final String SELECT="SELECT c.id,c.mascota_id AS \"mascotaId\",c.usuario_id AS \"usuarioId\",c.servicio_id AS \"servicioId\",s.nombre AS servicio,c.nombre_mascota AS \"nombreMascota\",c.especie,c.fecha::text AS fecha,c.hora::text AS hora,c.motivo,c.estado,c.fecha_solicitud AS \"fechaSolicitud\" FROM citas c JOIN servicios s ON s.id=c.servicio_id";
    public Object list(Integer user){return user==null?db.list(SELECT+" ORDER BY c.fecha DESC,c.hora DESC"):db.list(SELECT+" WHERE c.usuario_id=? ORDER BY c.fecha DESC,c.hora DESC",user);}
    public Map<String,Object> get(int id){var c=db.one(SELECT+" WHERE c.id=?",id);if(c==null)throw ApiError.missing("Cita no encontrada");return c;}
    public Object create(int user,Map<String,Object>b,String authorization){
        int service=id(b.get("servicioId")), petId=id(b.get("mascotaId"));
        String reason=text(b,"motivo",1,1000);
        var pet=pets.find(petId,user,authorization);
        String name=text(pet,"nombre",1,100),species=text(pet,"especie",1,20);
        if(!Set.of("Perro","Gato","Ave","Conejo","Otro").contains(species))throw ApiError.bad("Especie inválida");
        LocalDate date;LocalTime time;
        try{String d=text(b,"fecha",10,10),t=text(b,"hora",5,5);if(!d.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||!t.matches("[0-9]{2}:[0-9]{2}"))throw new IllegalArgumentException();date=LocalDate.parse(d);time=LocalTime.parse(t);if(!LocalDateTime.of(date,time).isAfter(LocalDateTime.now(ZoneId.of("America/Santiago"))))throw new IllegalArgumentException();}catch(Exception e){throw ApiError.bad("Fecha u hora inválida");}
        if(db.one("SELECT id FROM servicios WHERE id=?",service)==null)throw ApiError.missing("El usuario o servicio no existe");return get(Store.id(db.one("INSERT INTO citas(usuario_id,servicio_id,mascota_id,nombre_mascota,especie,fecha,hora,motivo) VALUES(?,?,?,?,?,?,?,?) RETURNING id",user,service,petId,name,species,date,time,reason)));}
    public Object state(int id,Map<String,Object>b){String state=text(b,"estado",1,20);if(!Set.of("Pendiente","Confirmada","Cancelada","Atendida").contains(state))throw ApiError.bad("Estado de cita inválido");if(db.update("UPDATE citas SET estado=? WHERE id=?",state,id)==0)throw ApiError.missing("Cita no encontrada");return get(id);}
    public Object reschedule(int id,Map<String,Object>b){
        LocalDate date; LocalTime time;
        try {
            String d=text(b,"fecha",10,10), t=text(b,"hora",5,5);
            if(!d.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||!t.matches("[0-9]{2}:[0-9]{2}"))throw new IllegalArgumentException();
            date=LocalDate.parse(d); time=LocalTime.parse(t);
            if(!LocalDateTime.of(date,time).isAfter(LocalDateTime.now(ZoneId.of("America/Santiago"))))throw new IllegalArgumentException();
        } catch(Exception e){throw ApiError.bad("El nuevo horario debe ser válido y futuro");}
        int updated=db.update("UPDATE citas SET fecha=?,hora=?,estado='Confirmada' WHERE id=? AND estado IN ('Pendiente','Confirmada')",date,time,id);
        if(updated==0){get(id);throw ApiError.conflict("Solo se pueden reagendar citas pendientes o confirmadas");}
        return get(id);
    }
}
