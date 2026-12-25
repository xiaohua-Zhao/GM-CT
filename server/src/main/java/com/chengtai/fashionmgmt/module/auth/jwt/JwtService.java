package com.chengtai.fashionmgmt.module.auth.jwt;

import com.chengtai.fashionmgmt.module.auth.config.JwtProperties;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 签发和解析服务。
 */
@Service
@RequiredArgsConstructor
public class JwtService {
    /** 文件访问令牌的用途标识，避免登录令牌与附件令牌互相冒用。 */
    private static final String FILE_ACCESS_SCOPE = "file-access";

    private final JwtProperties properties;

    /**
     * 为登录员工签发 Token。
     */
    public String generateToken(CtStaff staff) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(properties.getExpirationSeconds());
        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(String.valueOf(staff.getId()))
                .claim("staffCode", staff.getStaffCode())
                .claim("staffName", staff.getStaffName())
                .claim("loginName", staff.getLoginName())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey())
                .compact();
    }

    /**
     * 验证并解析 Token，签名、有效期或签发方不合法时抛出 JWT 异常。
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .requireIssuer(properties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 校验登录令牌，返回员工主键。
     * <p>带 scope 的令牌（附件访问令牌）签名与登录令牌相同，这里显式排除，
     * 避免一张只能读附件的凭证被拿来调用业务接口。</p>
     */
    public Long parseLoginToken(String token) {
        Claims claims = parseToken(token);
        if (claims.get("scope") != null) {
            throw new io.jsonwebtoken.JwtException("令牌用途不匹配：该令牌不能用于接口调用");
        }
        return Long.valueOf(claims.getSubject());
    }

    /**
     * 签发附件访问令牌。
     * <p>附件通过浏览器原生下载，请求头带不了 Authorization，需要一个可以放进
     * HttpOnly Cookie 的凭证；该令牌带 scope=file-access，不能用于调用业务接口。</p>
     */
    public String generateFileAccessToken(Long staffId) {
        Instant now = Instant.now();
        long ttl = fileAccessTtlSeconds();
        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(String.valueOf(staffId))
                .claim("scope", FILE_ACCESS_SCOPE)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttl)))
                .signWith(signingKey())
                .compact();
    }

    /** 附件访问令牌有效期，与登录令牌一致，避免登录态还在而附件提前失效。 */
    public long fileAccessTtlSeconds() {
        return properties.getExpirationSeconds();
    }

    /**
     * 校验附件访问令牌，返回员工主键；用途不匹配或非法时抛出 JWT 异常。
     */
    public Long parseFileAccessToken(String token) {
        Claims claims = parseToken(token);
        Object scope = claims.get("scope");
        if (scope == null || !FILE_ACCESS_SCOPE.equals(String.valueOf(scope))) {
            throw new io.jsonwebtoken.JwtException("令牌用途不匹配");
        }
        return Long.valueOf(claims.getSubject());
    }

    /**
     * 根据配置密钥创建 HMAC 签名密钥。
     */
    private SecretKey signingKey() {
        String secret = properties.getSecret();
        if (!StringUtils.hasText(secret)) {
            secret = readLocalSecret();
        }
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException("JWT_SECRET 未配置，请设置环境变量或提供 .jwt-secret.local");
        }
        byte[] bytes = secret.trim().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT secret 至少需要 32 个字节");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    /** 兼容 IDEA 本地启动：仅从忽略文件读取开发密钥，生产仍应使用环境变量。 */
    private String readLocalSecret() {
        for (Path path : new Path[]{Path.of(".jwt-secret.local"), Path.of("..", ".jwt-secret.local")}) {
            try {
                if (Files.isRegularFile(path)) return Files.readString(path).trim();
            } catch (Exception ignored) {
                // 尝试下一个本地路径
            }
        }
        return null;
    }
}
