package com.salamti.security;

import com.salamti.model.Utilisateur;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private final SecretKey cle;
    private final long dureeMs;

    public JwtService(@Value("${salamti.jwt.secret}") String secret,
                      @Value("${salamti.jwt.expiration-ms}") long dureeMs) {
        this.cle = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.dureeMs = dureeMs;
    }

    public String generer(Utilisateur u) {
        Date maintenant = new Date();
        return Jwts.builder()
                .subject(u.getEmail())
                .claim("role", u.getRole().name())
                .issuedAt(maintenant)
                .expiration(new Date(maintenant.getTime() + dureeMs))
                .signWith(cle)
                .compact();
    }

    /** Retourne l'email contenu dans le jeton, ou vide si le jeton est invalide ou expiré. */
    public Optional<String> emailDepuis(String jeton) {
        try {
            return Optional.ofNullable(
                    Jwts.parser().verifyWith(cle).build().parseSignedClaims(jeton).getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
