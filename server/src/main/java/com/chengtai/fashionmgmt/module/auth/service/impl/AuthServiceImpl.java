package com.chengtai.fashionmgmt.module.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.module.auth.config.AuthLogProperties;
import com.chengtai.fashionmgmt.module.auth.config.JwtProperties;
import com.chengtai.fashionmgmt.module.auth.dto.LoginRequest;
import com.chengtai.fashionmgmt.module.auth.dto.LoginResponse;
import com.chengtai.fashionmgmt.module.auth.dto.LoginUserInfo;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordChangeRequest;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordResetRequest;
import com.chengtai.fashionmgmt.module.auth.dto.RegisterRequest;
import com.chengtai.fashionmgmt.module.auth.dto.RegisterResponse;
import com.chengtai.fashionmgmt.module.auth.exception.AuthException;
import com.chengtai.fashionmgmt.module.auth.filter.AuthTraceFilter;
import com.chengtai.fashionmgmt.module.auth.jwt.JwtService;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.auth.service.AuthService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtPage;
import com.chengtai.fashionmgmt.module.ct.entity.CtPermission;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffRole;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPageMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPermissionMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffRoleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.ct.service.CtStaffService;
import com.chengtai.fashionmgmt.module.sys.entity.SysLoginLog;
import com.chengtai.fashionmgmt.module.sys.mapper.SysLoginLogMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 登录认证实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern REGISTER_LOGIN_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_.-]{2,49}$");
    private static final Pattern REGISTER_PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern REGISTER_ID_CARD_PATTERN = Pattern.compile(
            "^(?:[1-9]\\d{5}(?:18|19|20)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]|\\d{15})$");

    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final CtStaffRoleMapper staffRoleMapper;
    private final CtRoleMapper roleMapper;
    private final CtPermissionMapper permissionMapper;
    private final CtPageMapper pageMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuthLogProperties authLogProperties;
    private final AuthorizationService authorizationService;
    private final CompanyService companyService;
    private final CodeGeneratorService codeGeneratorService;
    private final CtStaffService staffService;

    /** 注册登录名默认值：直接复用人员管理的姓名转拼音逻辑。 */
    @Override
    public String previewRegisterLoginName(String name) {
        return staffService.previewPinyin(name);
    }

    /**
     * 自助注册员工账号：初始状态为未启用，不分配部门和角色，待管理员在人员管理中启用并授权。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegisterResponse register(RegisterRequest request) {
        String staffName = request.getStaffName() == null ? "" : request.getStaffName().trim();
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        String idCard = request.getIdCard() == null ? "" : request.getIdCard().trim().toUpperCase();
        String loginName = request.getLoginName() == null ? "" : request.getLoginName().trim();
        if (staffName.length() < 2 || staffName.length() > 50) {
            throw new BusinessValidationException("姓名长度需为2-50个字符");
        }
        if (!StringUtils.hasText(loginName)) {
            loginName = previewRegisterLoginName(staffName);
        }
        if (!REGISTER_PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessValidationException("请输入正确的11位手机号");
        }
        if (!REGISTER_ID_CARD_PATTERN.matcher(idCard).matches()) {
            throw new BusinessValidationException("身份证号格式不正确，应为15位或18位身份证号");
        }
        if (!REGISTER_LOGIN_NAME_PATTERN.matcher(loginName).matches()) {
            throw new BusinessValidationException("登录名需为3-50位字母、数字、下划线、点或短横线，且以字母或数字开头");
        }
        if (staffMapper.selectCount(new QueryWrapper<CtStaff>().eq("login_name", loginName)) > 0) {
            throw new BusinessValidationException("登录名已存在，请更换其他登录名");
        }
        if (staffMapper.selectCount(new QueryWrapper<CtStaff>().eq("phone", phone)) > 0) {
            throw new BusinessValidationException("该手机号已注册，请直接登录或更换手机号");
        }
        if (staffMapper.selectCount(new QueryWrapper<CtStaff>().eq("id_card", idCard)) > 0) {
            throw new BusinessValidationException("该身份证号已登记，请联系管理员或更换身份证号");
        }
        if (request.getPassword() == null || !request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessValidationException("两次输入的密码不一致");
        }
        validateNewPassword(request.getPassword());

        CtStaff staff = new CtStaff();
        staff.setStaffCode(codeGeneratorService.generate("STAFF").getPreviewCode());
        staff.setStaffName(staffName);
        staff.setLoginName(loginName);
        staff.setPhone(phone);
        staff.setIdCard(idCard);
        staff.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        staff.setStatus(BizEnums.StaffStatus.UNENABLED.getCode());
        staff.setSalaryType(1);
        staff.setRemark("自助注册，待管理员在人员管理中分配部门和角色并启用");
        staffMapper.insert(staff);
        log.info("[AUTH][REGISTER] staffId={} staffCode={} loginName={} status={}",
                staff.getId(), staff.getStaffCode(), staff.getLoginName(), staff.getStatus());
        return new RegisterResponse(staff.getId(), staff.getStaffCode(), staff.getStaffName(),
                staff.getLoginName(), staff.getStatus());
    }

    /**
     * 校验账号、密码和员工状态，成功后生成 JWT 并记录登录日志。
     */
    @Override
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        long startNanos = System.nanoTime();
        String loginName = request.getLoginName() == null ? "" : request.getLoginName().trim();

        // 登录账号支持登录名、手机号、姓名、身份证号四种方式，优先级：登录名 > 手机号 > 身份证号 > 姓名。
        List<CtStaff> candidates = staffMapper.selectList(new LambdaQueryWrapper<CtStaff>()
                .and(w -> w.eq(CtStaff::getLoginName, loginName)
                        .or().eq(CtStaff::getPhone, loginName)
                        .or().eq(CtStaff::getStaffName, loginName)
                        .or().eq(CtStaff::getIdCard, loginName))
                .last("LIMIT 20"));
        CtStaff staff = candidates.stream().filter(s -> loginName.equals(s.getLoginName())).findFirst().orElse(null);
        if (staff == null) {
            staff = candidates.stream().filter(s -> loginName.equals(s.getPhone())).findFirst().orElse(null);
        }
        if (staff == null) {
            staff = candidates.stream().filter(s -> loginName.equals(s.getIdCard())).findFirst().orElse(null);
        }
        if (staff == null) {
            List<CtStaff> byName = candidates.stream().filter(s -> loginName.equals(s.getStaffName())).collect(Collectors.toList());
            if (byName.size() > 1) {
                failLogin(null, null, loginName, "AUTH_ACCOUNT_AMBIGUOUS", "姓名匹配到多个员工", httpRequest, startNanos);
                throw new AuthException("姓名对应多个账号，请使用登录名、手机号或身份证号登录");
            }
            if (byName.size() == 1) staff = byName.get(0);
        }

        if (staff == null) {
            failLogin(null, null, loginName, "AUTH_ACCOUNT_NOT_FOUND", "登录账号不存在", httpRequest, startNanos);
            throw new AuthException("账号或密码错误");
        }
        if (!isActive(staff.getStatus())) {
            failLogin(staff.getId(), staff.getStaffCode(), loginName, "AUTH_ACCOUNT_DISABLED", "员工状态不可登录", httpRequest, startNanos);
            throw new AuthException("当前账号已停用或已离职，请联系管理员处理");
        }
        if (!StringUtils.hasText(staff.getPasswordHash())) {
            failLogin(staff.getId(), staff.getStaffCode(), loginName, "AUTH_PASSWORD_NOT_SET", "尚未设置登录密码", httpRequest, startNanos);
            throw new AuthException("当前账号尚未设置登录密码，请联系管理员");
        }

        boolean passwordMatched;
        try {
            passwordMatched = passwordEncoder.matches(request.getPassword(), staff.getPasswordHash());
        } catch (IllegalArgumentException ex) {
            failLogin(staff.getId(), staff.getStaffCode(), loginName, "AUTH_PASSWORD_HASH_INVALID", "密码密文格式异常", httpRequest, startNanos);
            throw new AuthException("账号或密码错误");
        }
        if (!passwordMatched) {
            failLogin(staff.getId(), staff.getStaffCode(), loginName, "AUTH_PASSWORD_MISMATCH", "登录密码错误", httpRequest, startNanos);
            throw new AuthException("账号或密码错误");
        }

        List<CtRole> roles = loadRoles(staff.getId());
        LoginUserInfo user = buildUserInfo(staff, roles);
        List<String> permissions = new ArrayList<>(authorizationService.permissions(staff.getId()));
        String token = jwtService.generateToken(staff);
        LocalDateTime tokenExpireAt = LocalDateTime.now().plusSeconds(jwtProperties.getExpirationSeconds());

        updateLastLogin(staff.getId());
        long costMs = costMs(startNanos);
        writeLoginLog(staff.getId(), staff.getStaffCode(), loginName, 1, "登录成功",
                null, httpRequest, costMs, tokenExpireAt);
        log.info("[AUTH][LOGIN_SUCCESS] staffId={} staffCode={} loginName={} ip={} clientType={} costMs={} tokenExpireAt={}",
                staff.getId(), staff.getStaffCode(), loginName, clientIp(httpRequest), clientType(httpRequest),
                costMs, tokenExpireAt.format(DATE_TIME_FORMATTER));

        return LoginResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(jwtProperties.getExpirationSeconds())
                .user(user)
                .permissions(permissions)
                .build();
    }

    /**
     * 根据员工 ID 加载部门、角色和权限，组装登录用户信息。
     */
    @Override
    public LoginUserInfo getUserInfo(Long staffId) {
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null || !isActive(staff.getStatus())) {
            throw new AuthException("登录状态已失效");
        }
        return buildUserInfo(staff, loadRoles(staffId));
    }

    @Override
    @Transactional
    public void changePassword(Long staffId, PasswordChangeRequest request) {
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null) throw new AuthException("登录状态已失效");
        if (!StringUtils.hasText(staff.getPasswordHash())
                || !passwordEncoder.matches(request.getOldPassword(), staff.getPasswordHash())) {
            throw new BusinessValidationException("原密码不正确");
        }
        validateNewPassword(request.getNewPassword());
        CtStaff update = new CtStaff();
        update.setId(staffId);
        update.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        staffMapper.updateById(update);
        log.info("[AUTH][PASSWORD_CHANGED] staffId={} loginName={}", staffId, staff.getLoginName());
    }

    @Override
    @Transactional
    public void resetPassword(Long staffId, PasswordResetRequest request) {
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null) throw new BusinessValidationException("员工不存在");
        validateNewPassword(request.getNewPassword());
        CtStaff update = new CtStaff();
        update.setId(staffId);
        update.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        staffMapper.updateById(update);
        log.info("[AUTH][PASSWORD_RESET] staffId={} loginName={}", staffId, staff.getLoginName());
    }

    private void validateNewPassword(String password) {
        if (!StringUtils.hasText(password) || password.length() < 8
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new BusinessValidationException("新密码至少8位，且必须同时包含字母和数字");
        }
    }

    /**
     * 统一记录登录失败日志并抛出认证异常，避免泄露具体校验细节。
     */
    private void failLogin(Long staffId, String staffCode, String loginName, String failureCode,
                           String message, HttpServletRequest request, long startNanos) {
        long costMs = costMs(startNanos);
        writeLoginLog(staffId, staffCode, loginName, 0, message, failureCode, request, costMs, null);
        log.warn("[AUTH][LOGIN_FAILED] loginName={} failureCode={} ip={} clientType={} costMs={}",
                loginName, failureCode, clientIp(request), clientType(request), costMs);
    }

    /**
     * 判断员工状态是否允许登录：未启用账号允许登录，但权限由 AuthorizationService 返回空集合，不能查看任何页面。
     */
    private boolean isActive(Integer status) {
        return com.chengtai.fashionmgmt.common.enums.BizEnums.StaffStatus.canLogin(status);
    }

    /**
     * 加载员工当前有效且启用的角色列表。
     */
    private List<CtRole> loadRoles(Long staffId) {
        return authorizationService.effectiveRoles(staffId);
    }

    /**
     * 组装登录用户基础信息、部门、角色编码和角色名称。
     */
    private LoginUserInfo buildUserInfo(CtStaff staff, List<CtRole> roles) {
        String deptName = null;
        if (staff.getDeptId() != null) {
            CtDept dept = deptMapper.selectById(staff.getDeptId());
            deptName = dept == null ? null : dept.getDeptName();
        }
        AuthorizationService.DataScope scope = authorizationService.dataScope(staff.getId());
        Long homeCompanyId = scope.homeCompanyId() == null ? 0L : scope.homeCompanyId();
        CtDept company = companyService.findValidCompany(homeCompanyId);
        // 员工所属部门指向的公司不存在/已停用时，按未归属具体公司处理（默认全部公司视图），避免顶栏和请求携带失效公司ID。
        if (company == null) homeCompanyId = 0L;
        List<LoginUserInfo.CompanyInfo> companies = companyService.listCompanies().stream()
                .map(item -> new LoginUserInfo.CompanyInfo(item.getId(), item.getDeptName()))
                .toList();
        return LoginUserInfo.builder()
                .id(staff.getId())
                .staffCode(staff.getStaffCode())
                .staffName(staff.getStaffName())
                .loginName(staff.getLoginName())
                .status(staff.getStatus())
                .deptId(staff.getDeptId())
                .deptName(deptName)
                .post(staff.getPost())
                .roles(roles.stream().map(CtRole::getRoleCode).toList())
                .roleNames(roles.stream().map(CtRole::getRoleName).toList())
                .permissions(new ArrayList<>(authorizationService.permissions(staff.getId())))
                .companyId(homeCompanyId)
                .companyName(company == null ? null : company.getDeptName())
                .crossCompany(scope.crossCompany())
                .companies(companies)
                .build();
    }

    /**
     * 聚合员工所属角色、部门和个人的页面权限，生成前端可用的权限标识。
     */
    private List<String> buildPermissions(CtStaff staff, List<CtRole> roles) {
        return new ArrayList<>(authorizationService.permissions(staff.getId()));
    }

    /**
     * 更新员工最后登录时间。
     */
    private void updateLastLogin(Long staffId) {
        CtStaff update = new CtStaff();
        update.setId(staffId);
        update.setLastLoginAt(LocalDateTime.now().format(DATE_TIME_FORMATTER));
        staffMapper.updateById(update);
    }

    /**
     * 写入登录成功或失败日志；日志异常不会影响主登录流程。
     */
    private void writeLoginLog(Long staffId, String staffCode, String loginName, int status, String message,
                               String failureCode, HttpServletRequest request, long costMs, LocalDateTime tokenExpireAt) {
        if (!authLogProperties.isLoginLogEnabled()) {
            return;
        }
        try {
            SysLoginLog loginLog = new SysLoginLog();
            loginLog.setStaffId(staffId);
            loginLog.setTraceId(truncate(MDC.get(AuthTraceFilter.TRACE_MDC_KEY), 40));
            loginLog.setStaffCode(truncate(staffCode, 20));
            loginLog.setLoginName(truncate(loginName, 50));
            loginLog.setLoginStatus(status);
            loginLog.setIpAddress(truncate(clientIp(request), 64));
            loginLog.setClientType(truncate(clientType(request), 20));
            loginLog.setUserAgent(truncate(request.getHeader("User-Agent"), 500));
            loginLog.setMessage(truncate(message, 200));
            loginLog.setFailureCode(truncate(failureCode, 30));
            loginLog.setCostMs((int) Math.min(costMs, Integer.MAX_VALUE));
            loginLog.setTokenExpireAt(tokenExpireAt);
            loginLog.setCreatedAt(LocalDateTime.now());
            loginLogMapper.insert(loginLog);
        } catch (Exception ex) {
            log.warn("[AUTH][LOGIN_LOG_WRITE_FAILED] error={}", ex.getMessage());
        }
    }

    /**
     * 将纳秒耗时转换为毫秒，供登录与访问日志统计。
     */
    private long costMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    /**
     * 根据 User-Agent 判断请求来自 PC、App、微信小程序或 API 客户端。
     */
    private String clientType(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return "UNKNOWN";
        }
        String lower = ua.toLowerCase();
        if (lower.contains("micromessenger")) {
            return "WECHAT_MINI";
        }
        if (lower.contains("okhttp") || lower.contains("android") || lower.contains("iphone")) {
            return "APP";
        }
        if (lower.contains("postman")) {
            return "API_CLIENT";
        }
        return "PC_WEB";
    }

    /**
     * 获取客户端真实 IP，优先读取代理转发头。
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return StringUtils.hasText(realIp) ? realIp : request.getRemoteAddr();
    }

    /**
     * 将字符串截断到指定长度，避免写入日志表时超长。
     */
    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
