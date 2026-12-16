package cl.duoc.backend.service;
import cl.duoc.backend.repository.Store;
import cl.duoc.backend.exception.ApiError;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static cl.duoc.backend.service.Validation.*;
@Service
public class CatalogService {
    final Store db;
    final CategoryService categories;
    public CatalogService(Store db,CategoryService categories){this.db=db;this.categories=categories;}
    static String table(String t){if(!Set.of("productos","servicios").contains(t))throw ApiError.missing("Recurso no encontrado");return t;}
    static String fields(String t){return t.equals("productos")?"id,nombre,precio,stock,codigo,categoria,categoria_id AS \"categoriaId\",principio_activo AS \"principioActivo\",presentacion,especie":"id,nombre,descripcion,precio,codigo,categoria,categoria_id AS \"categoriaId\",especie,duracion,observaciones";}
    static String singular(String t){return t.equals("productos")?"Producto":"Servicio";}
    public Object list(String t){return db.list("SELECT "+fields(table(t))+" FROM "+t+" ORDER BY id");}
    public int catalogId(String t,String id){try{return id(id);}catch(ApiError e){throw ApiError.missing(singular(t)+" no encontrado");}}
    public Object get(String t,int id){var m=db.one("SELECT "+fields(table(t))+" FROM "+t+" WHERE id=?",id);if(m==null)throw ApiError.missing(singular(t)+" no encontrado");return m;}
    @Transactional
    public Object save(String t,Integer id,Map<String,Object>b){table(t);boolean create=id==null;boolean prod=t.equals("productos");Map<String,Object> m=new LinkedHashMap<>();
        if(create||b.containsKey("nombre"))m.put("nombre",text(b,"nombre",1,150));if(create||b.containsKey("precio"))m.put("precio",price(b.get("precio")));
        if(prod){if(create||b.containsKey("stock"))m.put("stock",stock(b.get("stock")));}else if(create||b.containsKey("descripcion"))m.put("descripcion",text(b,"descripcion",1,10000));
        for(String k:prod?List.of("codigo","principioActivo","presentacion","especie"):List.of("codigo","especie","duracion","observaciones")){if(b.containsKey(k)){String v=text(b,k,0,1000);m.put(k.equals("principioActivo")?"principio_activo":k,k.equals("codigo")&&v.isBlank()?null:v);}}
        if(b.containsKey("categoriaId")||b.containsKey("categoria")) {
            var category=categories.assigned(t,b);
            m.put("categoria_id",category==null?null:category.get("id"));
            m.put("categoria",category==null?null:category.get("nombre"));
        }
        if(create){return db.one("INSERT INTO "+t+" ("+String.join(",",m.keySet())+") VALUES ("+String.join(",",Collections.nCopies(m.size(),"?"))+") RETURNING "+fields(t),m.values().toArray());}
        if(m.isEmpty())return get(t,id);var parts=new ArrayList<String>();var args=new ArrayList<Object>();m.forEach((k,v)->{parts.add(k+"=?");args.add(v);});args.add(id);var result=db.one("UPDATE "+t+" SET "+String.join(",",parts)+" WHERE id=? RETURNING "+fields(t),args.toArray());if(result==null)throw ApiError.missing(singular(t)+" no encontrado");return result;
    }
    public Object delete(String t,int id){if(db.update("DELETE FROM "+table(t)+" WHERE id=?",id)==0)throw ApiError.missing(singular(t)+" no encontrado");return Map.of("mensaje",singular(t)+" eliminado correctamente");}
}
