package com.chengtai.fashionmgmt.module.file.security;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.file.config.AttachmentProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * 附件访问控制。
 *
 * <p>拦截 /files/** 下的静态附件请求，要求携带登录后下发的文件访问凭证
 * （Cookie 或 Bearer 头），未登录一律 401，避免附件 URL 被转发后任何人都能下载。
 * 同时补齐安全响应头：禁止内容嗅探、非图片/PDF 强制下载，防止上传 HTML/SVG 后在本站直接执行。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileAccessFilter extends OncePerRequestFilter {
    private static final String FILE_PATH_PREFIX = "/files/";
    /** 允许浏览器直接预览的扩展名，其余一律按附件下载。 */
    private static final Set<String> INLINE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "bmp", "webp", "pdf", "txt");

    private final AttachmentProperties attachmentProperties;
    private final FileAccessCookieService fileAccessCookieService;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !attachmentProperties.isRequireAuth()
                || !request.getRequestURI().startsWith(FILE_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Long staffId = resolveStaffId(request);
        if (staffId == null) {
            writeUnauthorized(request, response);
            return;
        }
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "private, max-age=0, must-revalidate");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        String extension = extensionOf(request.getRequestURI());
        if (!INLINE_EXTENSIONS.contains(extension)) {
            // 非预览类文件强制下载，并带上文件名，避免浏览器存成无扩展名的 download
            String fileName = fileNameOf(request.getRequestURI());
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''" + encode(fileName));
        }
        chain.doFilter(request, response);
    }

    /** 依次尝试 Cookie 与 Authorization 头，返回通过校验的员工ID。 */
    private Long resolveStaffId(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (FileAccessCookieService.COOKIE_NAME.equals(cookie.getName())) {
                    Long staffId = fileAccessCookieService.verify(cookie.getValue());
                    if (staffId != null) return staffId;
                }
            }
        }
        String authorization = request.getHeader("Authorization");
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return fileAccessCookieService.verify(authorization.substring("Bearer ".length()));
        }
        return null;
    }

    /** 未登录时的响应：浏览器直接打开附件给出可读提示，脚本调用仍返回标准 JSON。 */
    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response) throws IOException {
        log.warn("[FILE][FORBIDDEN] uri={} ip={}", request.getRequestURI(), clientIp(request));
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String accept = request.getHeader("Accept");
        boolean browser = accept != null && accept.contains(MediaType.TEXT_HTML_VALUE);
        if (browser) {
            response.setContentType("text/html;charset=UTF-8");
            response.getWriter().write("<html><head><meta charset=\"utf-8\"><title>需要登录</title></head>"
                    + "<body style=\"font-family:sans-serif;padding:48px;color:#303133\">"
                    + "<h3>登录状态已失效</h3>"
                    + "<p>附件仅对已登录员工开放。请回到系统页面刷新后重试。</p>"
                    + "</body></html>");
            return;
        }
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), Result.fail(401, "登录状态已失效，请刷新系统后重试"));
    }

    private String extensionOf(String uri) {
        int dot = uri.lastIndexOf('.');
        if (dot < 0 || dot < uri.lastIndexOf('/')) return "";
        return uri.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** 取 URL 最后一段作为下载文件名。 */
    private String fileNameOf(String uri) {
        String name = uri.substring(uri.lastIndexOf('/') + 1);
        return name.isBlank() ? "attachment" : name;
    }

    /** URL 编码，用于 RFC 5987 的 filename* 参数。 */
    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) return forwarded.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
