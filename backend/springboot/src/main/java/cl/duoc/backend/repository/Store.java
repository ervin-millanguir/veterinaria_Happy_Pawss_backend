package cl.duoc.backend.repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.sql.Timestamp;
@Repository
public class Store {
    private final JdbcTemplate jdbc;
    public Store(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public List<Map<String,Object>> list(String sql,Object... args) {
        return jdbc.query(sql,(rs,row)-> {
            Map<String,Object> m=new LinkedHashMap<>(); var md=rs.getMetaData();
            for(int i=1;i<=md.getColumnCount();i++) {
                Object v=rs.getObject(i);
                if(v instanceof Timestamp t) v=t.toInstant().toString();
                m.put(md.getColumnLabel(i),v);
            }
            return m;
        },args);
    }
    public Map<String,Object> one(String sql,Object... args) { var rows=list(sql,args); return rows.isEmpty()?null:rows.getFirst(); }
    public int update(String sql,Object... args) { return jdbc.update(sql,args); }
    public static final String USER="SELECT u.id,u.nombre,u.apellido,u.rut,u.correo,u.telefono,u.activo,u.fecha_registro,u.creado_en,r.nombre AS rol FROM usuarios u JOIN roles r ON r.id=u.rol_id";
    public Map<String,Object> user(int id) { return one(USER+" WHERE u.id=?",id); }
    public static int id(Map<String,Object> m) { return ((Number)m.get("id")).intValue(); }
}
