package cl.duoc.backend.config;
import cl.duoc.backend.repository.Store;
import cl.duoc.backend.security.*;
import cl.duoc.backend.exception.ApiError;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.cors.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
@Configuration
public class SecurityConfig {
    @Bean
    org.springframework.security.core.userdetails.UserDetailsService
    disableDefaultUser() {
        return username -> {
            throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
                "Autenticacion exclusivamente mediante JWT");
        };
    }

    @Bean BCryptPasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
    @Bean CorsConfigurationSource cors(@Value("${hp.cors}") String origins){
        var c=new CorsConfiguration(); c.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(x->!x.isBlank()).toList()); c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS")); c.setAllowedHeaders(List.of("Authorization","Content-Type","Accept")); var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**",c); return source;
    }
    @Bean SecurityFilterChain filter(HttpSecurity http,Store store,Tokens tokens,@org.springframework.beans.factory.annotation.Qualifier("cors") CorsConfigurationSource cors) throws Exception {
        return http.csrf(c->c.disable()).cors(c->c.configurationSource(cors)).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).requestCache(c->c.disable()).formLogin(c->c.disable()).httpBasic(c->c.disable()).logout(c->c.disable())
        .authorizeHttpRequests(a->a
            .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
            .requestMatchers(org.springframework.http.HttpMethod.OPTIONS,"/**").permitAll()
            .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/health","/api/v1/health","/api/saludo","/api/v1/saludo","/api/docs","/api/docs/","/api/docs.json","/api/v1/docs.json","/api-docs","/api-docs/","/api-docs.json","/api/swagger-assets/**","/api/swagger-init.js").permitAll()
            .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/productos","/api/productos/*","/api/servicios","/api/servicios/*","/api/v1/productos","/api/v1/productos/*","/api/v1/servicios","/api/v1/servicios/*","/api/categorias","/api/categorias/*","/api/v1/categorias","/api/v1/categorias/*").permitAll()
            .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/contactos","/api/v1/contactos").permitAll()
            .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/auth/login","/api/v1/auth/login","/api/auth/registro","/api/v1/auth/registro","/api/auth/register","/api/v1/auth/register","/api/eco","/api/v1/eco").permitAll()
            .anyRequest().authenticated())
        .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->ApiFilter.fail(res,401,"Se requiere un JWT válido")))
        .addFilterBefore(new ApiFilter(store,tokens),UsernamePasswordAuthenticationFilter.class).build();
    }
    static class ApiFilter extends OncePerRequestFilter {
        final Store store; final Tokens tokens;
        final ContactRateLimiter contacts = new ContactRateLimiter();
        // Ventana por dirección del cliente directo; no confía en X-Forwarded-For arbitrario.
        record Window(long start,int count){} final Map<String,Window> attempts=new ConcurrentHashMap<>();
        ApiFilter(Store store,Tokens tokens){this.store=store;this.tokens=tokens;}
        static void fail(HttpServletResponse res,int status,String message)throws IOException{res.setStatus(status);res.setContentType("application/json");res.setCharacterEncoding("UTF-8");res.getWriter().write("{\"mensaje\":\""+message+"\"}");}
        @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
            String path=req.getServletPath().replaceFirst("^/api/v1(?=/)","/api"); String method=req.getMethod();
            if(path.equals("/api/auth/login") && method.equals("POST")){
                long now=System.currentTimeMillis(); attempts.entrySet().removeIf(e->now-e.getValue().start()>900000);
                Window w=attempts.compute(req.getRemoteAddr(),(k,v)->v==null?new Window(now,1):new Window(v.start(),v.count()+1));
                if(w.count()>10){fail(res,429,"Demasiados intentos. Inténtalo nuevamente en 15 minutos");return;}
            }
            if(path.equals("/api/contactos") && method.equals("POST") && !contacts.allow(req.getRemoteAddr(),System.currentTimeMillis())) {
                fail(res,429,"Demasiadas consultas. Espera un minuto antes de volver a enviar."); return;
            }
            boolean publicCatalog=method.equals("GET") && path.matches("/api/(productos|servicios|categorias)(/[^/]+)?");
            boolean pub=publicCatalog || (method.equals("POST") && path.equals("/api/contactos")) || method.equals("OPTIONS") || !path.startsWith("/api/") || (method.equals("GET") && (path.equals("/api/health") || path.equals("/api/saludo") || path.equals("/api/docs.json") || path.equals("/api/docs") || path.startsWith("/api/docs/") || path.startsWith("/api/swagger-assets/") || path.equals("/api/swagger-init.js"))) || (method.equals("POST") && List.of("/api/auth/login","/api/auth/register","/api/auth/registro","/api/eco").contains(path));
            if(!pub){
                String header=req.getHeader("Authorization");
                if(header==null || !header.matches("(?i)^Bearer\\s+\\S+$")){fail(res,401,"Se requiere un JWT válido");return;}
                try{
                    int id=tokens.verify(header.split("\\s+",2)[1]);var user=store.user(id);
                    if(user==null || !Boolean.TRUE.equals(user.get("activo"))){fail(res,401,"Cuenta inactiva o no encontrada");return;}
                    req.setAttribute("hp.user",user);SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(id,null,List.of(new SimpleGrantedAuthority("ROLE_"+Access.role(user.get("rol"))))));
                }catch(ApiError e){fail(res,e.status,e.getMessage());return;}catch(org.springframework.dao.DataAccessException e){fail(res,503,"No es posible validar la sesión en este momento");return;}
            }
            chain.doFilter(req,res);
        }
    }
}
