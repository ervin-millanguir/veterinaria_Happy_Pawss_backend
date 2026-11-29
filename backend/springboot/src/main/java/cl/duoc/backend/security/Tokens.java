package cl.duoc.backend.security;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jwt.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import cl.duoc.backend.exception.ApiError;
@Component
public class Tokens {
    private final byte[] key; private final String issuer,audience; private final long ttl;
    public Tokens(@Value("${hp.jwt.secret}") String secret,@Value("${hp.jwt.issuer}") String issuer,@Value("${hp.jwt.audience}") String audience,@Value("${hp.jwt.ttl}") String duration) {
        key=secret.getBytes(StandardCharsets.UTF_8); if(key.length<32) throw new IllegalArgumentException("JWT_SECRET mínimo 32 bytes");
        this.issuer=issuer; this.audience=audience; ttl=seconds(duration);
    }
    static long seconds(String s) { if(!s.matches("[1-9][0-9]*[smhd]")) throw new IllegalArgumentException("JWT_EXPIRES_IN: usar 1h, 30m, etc."); long n=Long.parseLong(s.substring(0,s.length()-1)); return Math.multiplyExact(n,switch(s.charAt(s.length()-1)){case 'm'->60;case 'h'->3600;case 'd'->86400;default->1;}); }
    public String issue(int id,String role) {
        try {
            Instant now=Instant.now(); var claims=new JWTClaimsSet.Builder().subject(String.valueOf(id)).claim("id",id).claim("rol",role).issuer(issuer).audience(audience).issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(ttl))).build();
            var jwt=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build(),claims); jwt.sign(new MACSigner(key)); return jwt.serialize();
        } catch(JOSEException e) { throw new IllegalStateException("No se pudo emitir JWT",e); }
    }
    public int verify(String token) {
        try {
            var jwt=SignedJWT.parse(token); if(!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(new MACVerifier(key))) throw new IllegalArgumentException();
            var c=jwt.getJWTClaimsSet(); Date now=new Date();
            if(!issuer.equals(c.getIssuer()) || c.getAudience()==null || !c.getAudience().contains(audience) || c.getExpirationTime()==null || !c.getExpirationTime().after(now) || (c.getNotBeforeTime()!=null && c.getNotBeforeTime().after(now))) throw new IllegalArgumentException();
            Object raw=c.getSubject()!=null?c.getSubject():c.getClaim("id"); String s=String.valueOf(raw); if(!s.matches("[0-9]+")) throw new IllegalArgumentException(); int id=Integer.parseInt(s); if(id<1) throw new IllegalArgumentException(); return id;
        } catch(Exception e) { throw new ApiError(401,"Token inválido o vencido"); }
    }
}
