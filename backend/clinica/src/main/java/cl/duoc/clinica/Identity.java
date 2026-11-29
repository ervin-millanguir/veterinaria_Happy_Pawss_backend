package cl.duoc.clinica;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.core.ParameterizedTypeReference;
@Service
class Identity {
    record Actor(int id,String role) {
        boolean staff(){return role.equals("ADMIN") || role.equals("RECEPCIONISTA");}
        void requireStaff(){if(!staff())throw new ApiProblem(403,"Acceso restringido al personal");}
    }
    private final RestClient client;
    Identity(@Value("${clinic.identity-url}") String url){
        var factory=new SimpleClientHttpRequestFactory();factory.setConnectTimeout(2000);factory.setReadTimeout(4000);
        client=RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }
    Actor verify(String authorization){
        if(authorization==null || !authorization.matches("(?i)^Bearer\\s+\\S+$"))throw new ApiProblem(401,"Se requiere un JWT válido");
        Map<String,Object> profile;
        try { profile=client.get().uri("/api/v1/auth/me").header("Authorization",authorization).retrieve().body(new ParameterizedTypeReference<Map<String,Object>>(){}); }
        catch(RestClientResponseException e){ if(e.getStatusCode().value()==401 || e.getStatusCode().value()==403)throw new ApiProblem(401,"Sesión inválida");throw new ApiProblem(503,"No se pudo validar la sesión"); }
        catch(RestClientException e){throw new ApiProblem(503,"No se pudo validar la sesión");}
        if(profile==null || !(profile.get("id") instanceof Number id) || !Boolean.TRUE.equals(profile.get("activo")))throw new ApiProblem(401,"Cuenta no activa");
        String role=switch(String.valueOf(profile.get("rol")).toLowerCase(Locale.ROOT)){case "admin","administrador"->"ADMIN";case "cliente","dueno_mascota"->"CLIENTE";case "recepcionista"->"RECEPCIONISTA";default->throw new ApiProblem(403,"Rol no autorizado");};
        return new Actor(id.intValue(),role);
    }
    // Recepción sólo registra fichas para clientes que ya solicitaron una cita.
    // El administrador también puede elegir clientes activos del módulo de usuarios.
    void verifyOwner(String authorization,Actor actor,int owner){
        actor.requireStaff();
        String endpoint=actor.role().equals("ADMIN")?"/api/v1/usuarios":"/api/v1/citas";
        try {
            var rows=client.get().uri(endpoint).header("Authorization",authorization).retrieve().body(new ParameterizedTypeReference<List<Map<String,Object>>>(){});
            if(rows!=null && rows.stream().anyMatch(r->{
                if(actor.role().equals("ADMIN")) return r.get("id") instanceof Number n && n.intValue()==owner && Boolean.TRUE.equals(r.get("activo")) && Set.of("cliente","dueno_mascota").contains(String.valueOf(r.get("rol")).toLowerCase(Locale.ROOT));
                return r.get("usuarioId") instanceof Number n && n.intValue()==owner;
            }))return;
            throw new ApiProblem(400,"Dueño no disponible; recepción requiere una cita registrada");
        }catch(RestClientResponseException e){if(e.getStatusCode().value()==401 || e.getStatusCode().value()==403)throw new ApiProblem(e.getStatusCode().value(),"Acceso rechazado por el servicio de identidad");throw new ApiProblem(503,"No se pudo comprobar el dueño");}
        catch(RestClientException e){throw new ApiProblem(503,"No se pudo comprobar el dueño");}
    }
}
