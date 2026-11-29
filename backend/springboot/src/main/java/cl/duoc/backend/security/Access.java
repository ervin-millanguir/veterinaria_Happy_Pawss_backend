package cl.duoc.backend.security;
import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import cl.duoc.backend.exception.ApiError;
import cl.duoc.backend.repository.Store;
public final class Access {
    private Access() {}
    public static String role(Object value) { return switch(String.valueOf(value).trim().toLowerCase(Locale.ROOT)){case "admin","administrador"->"ADMIN";case "cliente","dueno_mascota"->"CLIENTE";case "recepcionista"->"RECEPCIONISTA";default->"";}; }
    @SuppressWarnings("unchecked") public static Map<String,Object> user(HttpServletRequest req) { Object u=req.getAttribute("hp.user"); if(u==null) throw new ApiError(401,"Se requiere un JWT válido"); return (Map<String,Object>)u; }
    public static int id(HttpServletRequest req) { return Store.id(user(req)); }
    public static boolean admin(HttpServletRequest req) { return role(user(req).get("rol")).equals("ADMIN"); }
    public static void require(HttpServletRequest req,String... roles) { if(!List.of(roles).contains(role(user(req).get("rol")))) throw ApiError.forbidden("No tienes permisos para realizar esta acción"); }
}
