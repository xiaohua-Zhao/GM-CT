package com.chengtai.fashionmgmt.module.sys.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 审批流配置可选的角色、人员下拉数据。 */
@Data
public class ApprovalFlowOptionResponse {
    private List<RoleOption> roles = new ArrayList<>();
    private List<StaffOption> staffs = new ArrayList<>();

    @Data
    public static class RoleOption {
        private Long id;
        private String roleCode;
        private String roleName;
        private List<StaffOption> staffs = new ArrayList<>();
    }

    @Data
    public static class StaffOption {
        private Long id;
        private String staffCode;
        private String staffName;
        /** 登录名，供审批人员选择弹框按姓名/工号/登录名模糊查询。 */
        private String loginName;
        private Long deptId;
        private String deptName;
    }
}
