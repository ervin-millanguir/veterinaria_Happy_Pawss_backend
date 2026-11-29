package cl.duoc.backend.service;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import cl.duoc.backend.exception.ApiError;
public final class Validation {
    private Validation(){}
    public static String text(Map<String,Object> b,String k,int min,int max){Object v=b.get(k); if(!(v instanceof String s) || s.trim().length()<min || s.trim().length()>max)throw ApiError.bad("Campo inválido: "+k);return s.trim();}
    public static String optional(Map<String,Object> b,String k,String pattern){if(!b.containsKey(k)||"".equals(b.get(k))||b.get(k)==null)return null;String s=text(b,k,1,254);if(k.equals("rut"))s=s.replace(".","").toUpperCase(Locale.ROOT);if(!s.matches(pattern))throw ApiError.bad("Campo inválido: "+k);return s;}
    public static String email(Map<String,Object>b){String s=text(b,"correo",3,254).toLowerCase(Locale.ROOT);if(!s.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw ApiError.bad("El correo no es válido");return s;}
    public static String password(Map<String,Object>b,boolean login){if(!(b.get("contrasena") instanceof String s)||s.length()<(login?1:8)||s.getBytes(StandardCharsets.UTF_8).length>72)throw ApiError.bad("Contraseña inválida");return s;}
    public static int id(Object o){try{String s=String.valueOf(o);if(!s.matches("[0-9]+"))throw new IllegalArgumentException();int id=Integer.parseInt(s);if(id<1)throw new IllegalArgumentException();return id;}catch(Exception e){throw ApiError.bad("ID inválido");}}
    public static BigDecimal price(Object o){if(!(o instanceof Number n))throw ApiError.bad("Precio inválido");try{BigDecimal p=new BigDecimal(n.toString());if(p.signum()<0||p.compareTo(new BigDecimal("99999999.99"))>0)throw new IllegalArgumentException();return p;}catch(Exception e){throw ApiError.bad("Precio inválido");}}
    public static int stock(Object o){if(!(o instanceof Number n))throw ApiError.bad("Stock inválido");try{int i=new BigDecimal(n.toString()).intValueExact();if(i<0)throw new IllegalArgumentException();return i;}catch(Exception e){throw ApiError.bad("Stock inválido");}}
    public static String role(Object o){if(!(o instanceof String s)||!Set.of("ADMIN","CLIENTE","RECEPCIONISTA","administrador","recepcionista","dueno_mascota").contains(s))throw ApiError.bad("Rol inválido");return s;}
}
