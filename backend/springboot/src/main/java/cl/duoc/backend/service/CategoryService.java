package cl.duoc.backend.service;

import cl.duoc.backend.exception.ApiError;
import cl.duoc.backend.repository.Store;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import static cl.duoc.backend.service.Validation.*;

@Service
public class CategoryService {
    private final Store db;
    private static final String SELECT = "SELECT c.id,c.nombre,c.tipo,(SELECT count(*) FROM productos p WHERE p.categoria_id=c.id)+(SELECT count(*) FROM servicios s WHERE s.categoria_id=c.id) AS asignados FROM categorias c";
    public CategoryService(Store db) { this.db=db; }

    public Object list(String type) {
        if(type==null) return db.list(SELECT+" ORDER BY c.tipo,c.nombre");
        type(type);
        return db.list(SELECT+" WHERE c.tipo=? ORDER BY c.nombre",type);
    }
    public Object get(int id) {
        var category=db.one(SELECT+" WHERE c.id=?",id);
        if(category==null) throw ApiError.missing("Categoría no encontrada");
        return category;
    }
    private void type(String type) {
        if(!java.util.Set.of("productos","servicios").contains(type)) throw ApiError.bad("Tipo de categoría inválido");
    }
    @Transactional
    public Object save(Integer id,Map<String,Object> body) {
        String name=text(body,"nombre",1,100);
        if(id==null) {
            String type=text(body,"tipo",1,20);type(type);
            return get(Store.id(db.one("INSERT INTO categorias(nombre,tipo) VALUES(?,?) RETURNING id",name,type)));
        }
        var existing=db.one("SELECT id,tipo FROM categorias WHERE id=? FOR UPDATE",id);
        if(existing==null) throw ApiError.missing("Categoría no encontrada");
        if(body.containsKey("tipo") && !existing.get("tipo").equals(body.get("tipo"))) throw ApiError.bad("El tipo de una categoría no se puede cambiar");
        db.update("UPDATE categorias SET nombre=? WHERE id=?",name,id);
        // Conserva compatibilidad de lectura con clientes que todavía consumen categoria como texto.
        db.update("UPDATE "+existing.get("tipo")+" SET categoria=? WHERE categoria_id=?",name,id);
        return get(id);
    }
    @Transactional
    public Object delete(int id) {
        if(db.one("SELECT id FROM categorias WHERE id=? FOR UPDATE",id)==null) throw ApiError.missing("Categoría no encontrada");
        var category=(Map<?,?>)get(id);
        if(((Number)category.get("asignados")).longValue()>0) throw ApiError.conflict("La categoría tiene elementos asociados. Reasígnalos antes de eliminarla.");
        db.update("DELETE FROM categorias WHERE id=?",id);
        return Map.of("mensaje","Categoría eliminada correctamente");
    }
    public Map<String,Object> assigned(String resource,Map<String,Object> body) {
        Map<String,Object> category;
        if(body.containsKey("categoriaId")) {
            if(body.get("categoriaId")==null || "".equals(body.get("categoriaId"))) return null;
            category=db.one("SELECT id,nombre,tipo FROM categorias WHERE id=? FOR SHARE",id(body.get("categoriaId")));
        } else {
            String name=text(body,"categoria",0,100);
            if(name.isBlank()) return null;
            category=db.one("SELECT id,nombre,tipo FROM categorias WHERE tipo=? AND lower(translate(btrim(nombre),'ÁÉÍÓÚÜÑ','áéíóúüñ'))=lower(translate(btrim(?),'ÁÉÍÓÚÜÑ','áéíóúüñ')) FOR SHARE",resource,name);
        }
        if(category==null || !resource.equals(category.get("tipo"))) throw ApiError.bad("Selecciona una categoría existente del tipo correspondiente");
        return category;
    }
}
