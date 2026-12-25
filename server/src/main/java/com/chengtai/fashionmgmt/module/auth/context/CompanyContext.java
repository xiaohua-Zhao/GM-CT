package com.chengtai.fashionmgmt.module.auth.context;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * 当前请求的公司上下文：由 JwtAuthInterceptor 在鉴权后写入，请求结束清理。
 *
 * <p>homeCompanyId：登录人所属公司根部门ID（集团总部人员为 0）；
 * selectedCompanyId：本次请求选择的公司ID（0 表示全部公司，仅跨公司权限可用）；
 * 未传请求头时默认等于 homeCompanyId。</p>
 *
 * <p>所有业务写入统一使用 currentWriteCompanyId()；数据权限 SQL 过滤统一读取本上下文。</p>
 */
public final class CompanyContext {
    public static final String HEADER = "X-Company-Id";

    private static final ThreadLocal<Snapshot> HOLDER = new ThreadLocal<>();

    private CompanyContext() {
    }

    public static void set(Snapshot snapshot) {
        HOLDER.set(snapshot);
    }

    public static Snapshot get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /** 登录人所属公司（集团总部为 0）。 */
    public static Long homeCompanyId() {
        Snapshot s = HOLDER.get();
        return s == null ? null : s.homeCompanyId();
    }

    /** 当前请求所选公司：0=全部公司（仅跨公司权限），>0=指定公司；无上下文返回 null。 */
    public static Long selectedCompanyId() {
        Snapshot s = HOLDER.get();
        return s == null ? null : s.selectedCompanyId();
    }

    /** 当前是否处于「全部公司」视图（跨公司权限且选择 0）。 */
    public static boolean isAllCompanies() {
        Snapshot s = HOLDER.get();
        return s != null && s.crossCompany() && (s.selectedCompanyId() == null || s.selectedCompanyId() == 0L);
    }

    /**
     * 当前写入应归属的公司ID。
     * 指定了公司用指定公司；处于「全部公司」视图时用登录人所属公司。
     */
    public static Long currentWriteCompanyId() {
        Snapshot s = HOLDER.get();
        if (s == null) return null;
        if (s.selectedCompanyId() != null && s.selectedCompanyId() > 0) return s.selectedCompanyId();
        return s.homeCompanyId();
    }

    /**
     * 写入必须归属到具体公司时使用：集团总部人员在「全部公司」视图下没有所属公司，
     * 无法推断新单据归属，直接拦截并提示先切换公司，避免产生 company_id=0 的孤立数据。
     */
    public static Long requireWriteCompanyId() {
        Long companyId = currentWriteCompanyId();
        if (companyId == null || companyId <= 0) {
            throw new com.chengtai.fashionmgmt.common.BusinessValidationException(
                    "当前处于「全部公司」视图，请先在顶栏选择具体公司后再新增数据");
        }
        return companyId;
    }

    /**
     * 数据权限 SQL 过滤使用的公司ID：
     * - 跨公司且选择全部公司：返回 null（不限制 company_id）；
     * - 其余情况返回需要过滤的公司ID（可能为 0，表示登录人未归属任何公司，按 company_id=0 兜底隔离）。
     */
    public static Long filterCompanyId() {
        Snapshot s = HOLDER.get();
        if (s == null) return null;
        if (s.crossCompany() && (s.selectedCompanyId() == null || s.selectedCompanyId() == 0L)) return null;
        if (s.selectedCompanyId() != null && s.selectedCompanyId() > 0) return s.selectedCompanyId();
        return s.homeCompanyId() == null ? 0L : s.homeCompanyId();
    }

    /** 当前请求是否有登录人公司上下文。 */
    public static boolean available() {
        return HOLDER.get() != null;
    }

    /**
     * 公司上下文快照。
     *
     * @param staffId           登录员工ID
     * @param homeCompanyId     所属公司ID
     * @param selectedCompanyId 当前选择公司ID（0=全部公司）
     * @param crossCompany      是否具备跨公司权限
     * @param deptWide          数据范围为「本公司全部」（全公司授权范围）
     * @param ownOnly           数据范围是否为「仅本人」
     * @param deptIds           数据范围为「本部门及下级」时的部门集合（仅本公司内）
     */
    public record Snapshot(Long staffId, Long homeCompanyId, Long selectedCompanyId, boolean crossCompany,
                           boolean deptWide, boolean ownOnly, Set<Long> deptIds) {
        public Snapshot {
            deptIds = deptIds == null ? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(deptIds));
        }
    }
}