package com.chengtai.fashionmgmt.common;

import java.util.List;

/**
 * 公共业务字符串常量。
 *
 * <p>只集中存放跨模块复用的业务协议值、权限动作、流程展示状态和默认值；
 * 数据库字段名、日志标识、接口路径等结构性字符串仍保留在对应定义处。</p>
 */
public final class Constants {
    private Constants() {
    }

    /** 订单审核动作结果。 */
    public static final class AuditResult {
        public static final String PASS = "pass";
        public static final String REJECT = "reject";

        private AuditResult() {
        }
    }

    /** 页面动作权限标识，与 t_ct_permission.action_code 保持一致。 */
    public static final class PermissionAction {
        public static final String VIEW = "view";
        public static final String ADD = "add";
        public static final String EDIT = "edit";
        public static final String DELETE = "delete";
        public static final String APPROVE = "approve";
        public static final String ALL = "*";

        private PermissionAction() {
        }
    }

    /** 内置角色编码。 */
    public static final class RoleCode {
        public static final String ADMIN = "ADMIN";
        public static final String BOSS = "BOSS";
        public static final String FINANCE_MANAGER = "FIN_MANAGER";

        private RoleCode() {
        }
    }

    /** 流程进度展示状态。 */
    public static final class ProgressState {
        public static final String DONE = "done";
        public static final String CURRENT = "current";
        public static final String PENDING = "pending";
        public static final String CLOSED = "closed";

        private ProgressState() {
        }
    }

    /** 通用业务类型/附件类型。 */
    public static final class BizType {
        public static final String SAMPLE = "sample";
        public static final String REIMBURSE = "reimburse";

        private BizType() {
        }
    }

    /** 附件分类名称。 */
    public static final class AttachmentCategory {
        public static final String SAMPLE = "样衣附件";
        public static final String REIMBURSE = "报账附件";
        /** 报账附件可选类型，顺序即页面上传下拉顺序，第一个为默认值。 */
        public static final List<String> REIMBURSE_TYPES = List.of("报账附件", "发票", "账单/对账单", "付款凭证", "其他");

        private AttachmentCategory() {
        }
    }

    /** 通用默认值。 */
    public static final class DefaultValue {
        public static final String CURRENCY_CNY = "CNY";
        public static final String EMPTY_TEXT = "";

        private DefaultValue() {
        }
    }

    /** 资金流水来源类型，和 t_fin_flow.source_type 保持一致。 */
    public static final class FlowSourceType {
        public static final int REIMBURSE = 8;

        private FlowSourceType() {
        }
    }

    /** 通用通配符。 */
    public static final class Wildcard {
        public static final String ALL = "*";
        public static final String COLON = ":";

        private Wildcard() {
        }
    }
}
