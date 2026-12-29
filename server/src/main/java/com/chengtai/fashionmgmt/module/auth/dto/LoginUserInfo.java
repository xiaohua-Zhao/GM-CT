package com.chengtai.fashionmgmt.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 登录用户基础信息。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginUserInfo {
    private Long id;
    private String staffCode;
    private String staffName;
    private String loginName;
    private Integer status; // 员工状态：0 未启用、1 试用、2 在职、3 离职、4 停用
    private Long deptId;
    private String deptName;
    private String post;
    private List<String> roles;
    private List<String> roleNames;
    private List<String> permissions;
    private Long companyId; // 所属公司ID（公司根部门ID，集团总部员工为0）
    private String companyName; // 所属公司名称
    private Boolean crossCompany; // 是否具备跨公司权限（可切换全部公司/其他公司）
    private List<CompanyInfo> companies; // 可选公司列表（跨公司权限用户用于顶栏下拉）

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompanyInfo {
        private Long id;
        private String name;
    }
}
