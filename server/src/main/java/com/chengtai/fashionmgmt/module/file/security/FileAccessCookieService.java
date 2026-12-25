package com.chengtai.fashionmgmt.module.file.security;

import com.chengtai.fashionmgmt.module.auth.jwt.JwtService;
import com.chengtai.fashionmgmt.module.file.config.AttachmentProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 附件访问凭证。
 *
 * <p>附件走浏览器原生下载（页面里是 &lt;a target="_blank"&gt; 链接），
 * 请求带不了 Authorization 头，所以用一张只作用于 /files 路径的 HttpOnly Cookie 承载访问凭证。
 * Cookie 里放的是独立的“文件访问令牌”，不能当登录令牌调用业务接口，
 * 即使被拿到也只能读附件，不能越权调用 API。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileAccessCookieService {
    /** 附件访问 Cookie 名。 */
    public static final String COOKIE_NAME = "gmct_file";
    /** Cookie 作用路径，只发给附件目录。 */
    public static final String COOKIE_PATH = "/files";
    /** Cookie 有效期（秒），与文件访问令牌保持一致。 */
    private long cookieMaxAgeSeconds() {
        return jwtService.fileAccessTtlSeconds();
    }

    private final JwtService jwtService;
    private final AttachmentProperties attachmentProperties;

    /** 是否开启附件访问鉴权（关闭后回退为公开静态资源，仅用于紧急排障）。 */
    public boolean requireAuth() {
        return attachmentProperties.isRequireAuth();
    }

    /**
     * 构造登录态下发的 Set-Cookie 头。HttpOnly + SameSite=Lax，
     * 只在同站顶浏览（点击链接新开标签页）时随请求发送。
     */
    public String buildSetCookieHeader(Long staffId, boolean secure) {
        StringBuilder header = new StringBuilder()
                .append(COOKIE_NAME).append('=').append(jwtService.generateFileAccessToken(staffId))
                .append("; Path=").append(COOKIE_PATH)
                .append("; Max-Age=").append(cookieMaxAgeSeconds())
                .append("; HttpOnly")
                .append("; SameSite=Lax");
        if (secure) {
            header.append("; Secure");
        }
        return header.toString();
    }

    /** 校验 Cookie 或请求头里的文件访问令牌，返回员工ID；非法返回 null。 */
    public Long verify(String token) {
        if (token == null || token.isBlank()) return null;
        String value = token.trim();
        try {
            return jwtService.parseFileAccessToken(value);
        } catch (Exception ex) {
            log.debug("[FILE][TOKEN_INVALID] errorType={}", ex.getClass().getSimpleName());
        }
        // 附件也接受登录令牌（例如脚本或接口调试时直接用 Bearer 访问附件）
        try {
            return jwtService.parseLoginToken(value);
        } catch (Exception ex) {
            log.debug("[FILE][TOKEN_INVALID_LOGIN] errorType={}", ex.getClass().getSimpleName());
            return null;
        }
    }
}
