<template>
  <section class="content-panel company-accounts-panel">
    <div class="panel-heading">
      <div>
        <h3>公共账户</h3>
        <p>统一管理公司银行卡、现金及微信/支付宝账户，所有公司收支流水归属到对应账户，并按月查看收支情况。</p>
      </div>
      <div class="panel-heading-actions">
        <el-button @click="goFlows">去登记收支</el-button>
        <el-button v-if="canAddAccount" type="primary" :loading="loading" @click="openAccountDialog()">＋ 新增公司账户</el-button>
      </div>
    </div>

    <div class="summary-grid" v-loading="loading">
      <div class="summary-card">
        <span class="summary-label">公共账户总余额</span>
        <strong class="summary-value">{{ money(summary.totalBalance) }}</strong>
        <small class="summary-sub">启用 {{ summary.activeCount }} 个 / 共 {{ accounts.length }} 个账户</small>
      </div>
      <div class="summary-card">
        <span class="summary-label">{{ monthLabel(currentMonth) }}支出（全部账户）</span>
        <strong class="summary-value red">{{ money(summary.currentMonthExpense) }}</strong>
        <small class="summary-sub">已审核付款 + 费用支出</small>
      </div>
      <div class="summary-card">
        <span class="summary-label">{{ monthLabel(lastMonth) }}支出（全部账户）</span>
        <strong class="summary-value">{{ money(summary.lastMonthExpense) }}</strong>
        <small class="summary-sub">点击账户卡片可查看明细</small>
      </div>
      <div class="summary-card">
        <span class="summary-label">{{ monthLabel(currentMonth) }}收入（全部账户）</span>
        <strong class="summary-value green">{{ money(summary.currentMonthIncome) }}</strong>
        <small class="summary-sub">账户调度不计入收支统计</small>
      </div>
    </div>

    <div class="section-head">
      <div>
        <span class="section-title">公共账户</span>
        <span class="section-sub">共 {{ accounts.length }} 个账户</span>
      </div>
      <el-button text :loading="loading" @click="refreshAll">刷新</el-button>
    </div>

    <div v-if="!loading && !accounts.length" class="empty-card">
      还没有公共账户，点击右上角「新增公司账户」添加。
    </div>

    <div class="accounts-grid">
      <article
        v-for="acc in accounts"
        :key="acc.id"
        class="account-card"
        :class="{ disabled: Number(acc.status) !== 1 }"
      >
        <div class="account-main">
          <div class="account-top">
            <div class="account-info">
              <div class="account-name">{{ acc.accountName }}</div>
              <div class="account-bank">{{ accountSub(acc) }}</div>
              <div class="account-no">{{ accountNoLine(acc) }}</div>
              <div class="account-bank manager-line">账户管理人员：{{ acc.managerName || '未指定' }}</div>
              <div class="account-bank manager-line">适用公司：{{ Number(acc.useCompanyId || 0) > 0 ? (acc.useCompanyName || '指定公司') : '通用' }}</div>
            </div>
            <div class="tags">
              <span v-if="Number(acc.isDefault) === 1" class="tag blue">默认</span>
              <span class="tag" :class="Number(acc.status) === 1 ? 'green' : 'gray'">
                {{ Number(acc.status) === 1 ? '启用' : '停用' }}
              </span>
            </div>
          </div>
          <div class="balance-row">
            <div>
              <div class="balance-label">当前金额 / 账户余额</div>
              <div class="balance-value">{{ money(acc.currentBalance) }}</div>
            </div>
            <div class="balance-meta">
              <div>类型：{{ typeLabel(acc.accountType) }}</div>
              <div v-if="Number(acc.currentBalance || 0) <= lowBalanceThreshold && Number(acc.status) === 1" class="low-balance-tip">
                余额偏低，可申请其他账户调度
              </div>
            </div>
          </div>
        </div>
        <div class="account-stats">
          <div class="stat-cell clickable" title="点击查看上月支出流水" @click="openFlows(acc, lastMonth, 'expense')">
            <div class="stat-label">上月支出</div>
            <div class="stat-value expense">{{ money(acc.lastMonthExpense) }}</div>
            <div class="stat-hint">{{ monthLabel(lastMonth) }} · 点击查看</div>
          </div>
          <div class="stat-cell clickable" title="点击查看当月支出流水" @click="openFlows(acc, currentMonth, 'expense')">
            <div class="stat-label">当月支出</div>
            <div class="stat-value expense">{{ money(acc.currentMonthExpense) }}</div>
            <div class="stat-hint">{{ monthLabel(currentMonth) }} · 点击查看</div>
          </div>
          <div class="stat-cell">
            <div class="stat-label">当月收入</div>
            <div class="stat-value income">{{ money(acc.currentMonthIncome) }}</div>
            <div class="stat-hint">{{ monthLabel(currentMonth) }}</div>
          </div>
        </div>
        <div class="account-foot">
          <span class="account-remark" :title="acc.remark || ''">{{ acc.remark || '暂无备注' }}</span>
          <div class="account-ops">
            <el-button v-if="canAddAccount" link type="primary" :disabled="Number(acc.status) !== 1" @click="openTransferDialog(acc)">申请调度</el-button>
            <el-button link type="primary" @click="openFlows(acc, '', '')">查看流水</el-button>
            <el-button v-if="canEditAccount" link type="primary" @click="openAccountDialog(acc)">编辑</el-button>
            <el-button v-if="canDeleteAccount" link type="danger" @click="removeAccount(acc)">删除</el-button>
          </div>
        </div>
      </article>
    </div>
    <div class="account-tip">
      提示：点击「当月支出」「上月支出」可直接查看对应月份的支出流水；点击「查看流水」可查看该账户全部流水。账户调度不计入公司收入、支出、成本统计。
    </div>

    <!-- 调度申请记录：展示审批进度，审批人可在此直接审核 -->
    <div class="section-head transfer-section-head">
      <div>
        <span class="section-title">调度申请记录</span>
        <span class="section-sub">提交后按所选审批流逐级审批，审批通过后才生成调度流水并更新账户余额</span>
      </div>
      <div class="transfer-toolbar">
        <el-radio-group v-model="transferScope" size="small" @change="searchTransfers">
          <el-radio-button value="all">全部</el-radio-button>
          <el-radio-button value="todo">待我审批</el-radio-button>
          <el-radio-button value="mine">我的申请</el-radio-button>
        </el-radio-group>
        <el-select v-model="transferQuery.status" clearable placeholder="状态" style="width:110px" @change="searchTransfers">
          <el-option label="审批中" :value="0" />
          <el-option label="已完成" :value="1" />
          <el-option label="已驳回" :value="2" />
          <el-option label="已取消" :value="3" />
        </el-select>
        <el-input
          v-model="transferQuery.keyword"
          clearable
          placeholder="搜索调度单号 / 申请人 / 审批流 / 原因"
          style="width:230px"
          @keyup.enter="searchTransfers"
          @clear="searchTransfers"
        />
        <el-button type="primary" plain @click="searchTransfers">查询</el-button>
      </div>
    </div>
    <el-table v-loading="transferLoading" :data="transferRows" border stripe empty-text="暂无调度申请记录">
      <el-table-column prop="transferNo" label="调度单号" width="145" />
      <el-table-column prop="sourceAccountName" label="调出账户" min-width="140" show-overflow-tooltip />
      <el-table-column prop="targetAccountName" label="调入账户" min-width="140" show-overflow-tooltip />
      <el-table-column label="调度金额" width="120" align="right">
        <template #default="{ row }"><span class="money-transfer">{{ money(row.amount) }}</span></template>
      </el-table-column>
      <el-table-column prop="transferDate" label="调度日期" width="105" />
      <el-table-column prop="applicantName" label="申请人" width="90" />
      <el-table-column prop="flowName" label="审批流" min-width="140" show-overflow-tooltip />
      <el-table-column label="当前节点" width="110" show-overflow-tooltip>
        <template #default="{ row }">{{ Number(row.status) === 0 ? (row.currentNodeName || '—') : '—' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="transferStatusTag(row.status)" effect="light">{{ transferStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="330" align="center">
        <template #default="{ row }">
          <div class="transfer-actions">
            <el-button link type="primary" @click="openTransferDetail(row)">查看进度</el-button>
            <el-button v-if="canApproveTransfer(row)" link type="success" @click="approveTransfer(row)">通过</el-button>
            <el-button v-if="canApproveTransfer(row)" link type="danger" @click="openTransferReject(row)">驳回</el-button>
            <el-button v-if="row.canReassign" link type="warning" @click="openTransferReassign(row)">改派</el-button>
            <el-button v-if="row.canResubmit" link type="primary" @click="openTransferDialogForResubmit(row)">重新申请</el-button>
            <el-button v-if="row.canCancel" link type="warning" @click="cancelTransfer(row)">撤回</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <div class="flow-pagination">
      <el-pagination
        v-model:current-page="transferCurrent"
        v-model:page-size="transferSize"
        :total="transferTotal"
        layout="total, prev, pager, next"
        @current-change="loadTransfers"
      />
    </div>

    <!-- 新增 / 编辑公司账户 -->
    <el-dialog v-model="accountDialogVisible" :title="editingId ? '编辑公司账户' : '新增公司账户'" width="720px" destroy-on-close append-to-body>
      <p class="dialog-sub">维护公司自己的银行账户，以及现金、微信、支付宝等虚拟账户</p>
      <el-form label-width="112px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="账户形态" required>
              <el-select v-model="accountForm.accountForm" style="width:100%" @change="onFormChange">
                <el-option label="银行账户" :value="1" />
                <el-option label="虚拟账户（现金/微信/支付宝等）" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="账户类型" required>
              <el-select v-model="accountForm.accountType" style="width:100%">
                <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="账户名称" required>
              <el-input v-model="accountForm.accountName" maxlength="80" placeholder="如：成泰服装厂基本户 / 成泰微信收款账户" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用公司">
              <el-select v-model="accountForm.useCompanyId" style="width:100%">
                <el-option v-for="item in accountCompanyOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <div class="form-hint code-hint">通用=所有公司可用；指定公司=仅该公司可用</div>
            </el-form-item>
          </el-col>
          <template v-if="isBankForm">
            <el-col :span="12">
              <el-form-item label="开户行" required>
                <el-input v-model="accountForm.bankName" maxlength="60" placeholder="如：中国建设银行" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="开户支行">
                <el-input v-model="accountForm.branchName" maxlength="80" placeholder="如：郑州高新技术产业开发区支行" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="银行卡号" required>
                <el-input v-model="accountForm.accountNo" maxlength="40" placeholder="银行卡号" />
              </el-form-item>
            </el-col>
          </template>
          <el-col v-else :span="24">
            <el-form-item label="账户编号">
              <el-input v-model="accountForm.accountNo" maxlength="40" placeholder="选填，如现金备用金 / 微信商户号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="账户管理人员" required>
              <div class="picker-field">
                <el-input :model-value="managerDisplay" disabled placeholder="请选择账户管理人员" />
                <el-button @click="openStaffPicker">选择</el-button>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="期初 / 当前余额">
              <el-input-number v-model="accountForm.openingBalance" :precision="2" :step="100" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="accountForm.status" style="width:100%">
                <el-option label="启用" :value="1" />
                <el-option label="停用" :value="0" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否默认账户">
              <el-select v-model="accountForm.isDefault" style="width:100%">
                <el-option label="否" :value="0" />
                <el-option label="是" :value="1" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用日期">
              <el-date-picker v-model="accountForm.effDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="accountForm.remark" maxlength="200" placeholder="选填，如用途说明" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="accountDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAccount">保存</el-button>
      </template>
    </el-dialog>

    <!-- 复用通用档案选择弹框：选择账户管理人员 -->
    <LookupPickerDialog
      v-model="staffPickerVisible"
      title="选择账户管理人员"
      :rows="staffOptions"
      :columns="staffPickerColumns"
      :filters="staffPickerFilters"
      :selected-key="accountForm.managerId"
      @confirm="selectManager"
    />

    <!-- 账户资金调度申请 -->
    <el-dialog v-model="transferDialogVisible" :title="transferResubmitId ? '重新提交调度申请' : '账户资金调度申请'" width="620px" destroy-on-close append-to-body>
      <p class="dialog-sub">为「{{ transferForm.targetAccountName }}」申请从其他公共账户调入资金，提交后按所选审批流逐级审批，审批通过后才生成调度流水。</p>
      <el-alert
        v-if="!transferFlowOptions.length"
        type="warning"
        :closable="false"
        show-icon
        class="config-tip"
        title="暂无可用的公共账户审批流，请先到“基础信息管理 → 审批流配置”新增并启用使用类型为“公共账户”的审批流"
      />
      <el-form label-width="160px">
        <el-form-item label="调入账户（需用款账户）" required>
          <el-input :model-value="transferForm.targetAccountName + ' · 当前余额 ' + money(transferForm.targetBalance)" disabled />
        </el-form-item>
        <el-form-item label="调出账户（资金来源账户）" required>
          <el-select v-model="transferForm.sourceAccountId" filterable placeholder="选择调出账户" style="width:100%">
            <el-option
              v-for="item in sourceAccountOptions"
              :key="item.id"
              :label="item.accountName + ' · 当前余额 ' + money(item.currentBalance)"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="调度金额" required>
          <el-input-number v-model="transferForm.amount" :min="0.01" :precision="2" :step="100" style="width:100%" />
        </el-form-item>
        <el-form-item label="调度日期">
          <el-date-picker v-model="transferForm.transferDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
        </el-form-item>
        <el-form-item label="审批流" required>
          <el-select v-model="transferForm.flowId" placeholder="请选择公共账户审批流" style="width:100%">
            <el-option v-for="flow in transferFlowOptions" :key="flow.id" :label="flow.flowName" :value="flow.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="transferFlowNodes.length" label="审批节点">
          <div class="flow-node-preview">
            <template v-for="(node, index) in transferFlowNodes" :key="node.id || index">
              <span class="flow-node-chip">{{ flowNodeLabel(node) }}</span>
              <span v-if="index < transferFlowNodes.length - 1" class="flow-node-arrow">→</span>
            </template>
          </div>
        </el-form-item>
        <el-form-item label="申请人">
          <el-input :model-value="currentUserName" disabled />
        </el-form-item>
        <el-form-item label="目标账户管理人员">
          <el-input :model-value="transferForm.targetManagerName || '未指定'" disabled />
        </el-form-item>
        <el-form-item label="调度原因">
          <el-input v-model="transferForm.reason" maxlength="500" placeholder="如：现金账户备付金不足，申请从基本户调拨" />
        </el-form-item>
      </el-form>
      <div class="transfer-tip" :class="{ danger: transferAfter < 0 }">
        调出账户当前余额 {{ money(sourceBalance) }}，调度后余额
        <strong>{{ money(transferAfter) }}</strong>
        <span v-if="transferAfter < 0">（余额不足）</span>。
      </div>
      <div class="transfer-tip">
        规则说明：提交后按所选审批流逐级审批，审批通过后调出账户与调入账户各生成一条「账户调度」流水并更新余额，
        <strong>不计入公司收入、支出、成本统计</strong>。
      </div>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="transferSaving" @click="submitTransfer">{{ transferResubmitId ? '重新提交申请' : '提交调度申请' }}</el-button>
      </template>
    </el-dialog>

    <!-- 调度申请进度 -->
    <el-dialog v-model="transferDetailVisible" title="调度申请进度" width="880px" top="6vh" destroy-on-close append-to-body>
      <div v-loading="transferDetailLoading">
        <el-descriptions v-if="transferDetail" :column="2" border>
          <el-descriptions-item label="调度单号">{{ transferDetail.transferNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="transferStatusTag(transferDetail.status)" effect="light">{{ transferStatusLabel(transferDetail.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="调出账户">{{ transferDetail.sourceAccountName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="调入账户">{{ transferDetail.targetAccountName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="调度金额"><strong>{{ money(transferDetail.amount) }}</strong></el-descriptions-item>
          <el-descriptions-item label="调度日期">{{ transferDetail.transferDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="申请人">{{ transferDetail.applicantName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ transferDetail.submitTime || '—' }}</el-descriptions-item>
          <el-descriptions-item label="审批流" :span="2">{{ transferDetail.flowName || '—' }}</el-descriptions-item>
          <el-descriptions-item v-if="Number(transferDetail.status) === 0" label="当前审批节点" :span="2">
            {{ transferDetail.currentNodeName || '—' }}
            <span v-if="transferDetail.currentApproverName" class="current-approver">（当前审核人：{{ transferDetail.currentApproverName }}）</span>
          </el-descriptions-item>
          <el-descriptions-item label="调度原因" :span="2">{{ transferDetail.reason || '—' }}</el-descriptions-item>
          <el-descriptions-item v-if="transferDetail.rejectReason" label="驳回原因" :span="2">
            <span class="reject-text">{{ transferDetail.rejectReason }}</span>
          </el-descriptions-item>
          <el-descriptions-item v-if="transferDetail.outFlowNo || transferDetail.inFlowNo" label="已生成调度流水" :span="2">
            转出 {{ transferDetail.outFlowNo || '—' }} / 转入 {{ transferDetail.inFlowNo || '—' }}
          </el-descriptions-item>
        </el-descriptions>
        <template v-if="transferDetail?.approvals?.length">
          <h4 class="detail-section-title">审批进度</h4>
          <el-table :data="transferDetail.approvals" border size="small">
            <el-table-column label="顺序" width="60" align="center"><template #default="{ row }">{{ row.seqNo }}</template></el-table-column>
            <el-table-column prop="nodeName" label="节点名称" width="130" show-overflow-tooltip />
            <el-table-column label="审批人" min-width="150">
              <template #default="{ row }">
                {{ Number(row.assignType) === 2 ? '人员：' + (row.staffName || '—') : '角色：' + (row.roleName || '—') }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="approvalNodeTag(row)" effect="light" size="small">{{ approvalNodeLabel(row) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="actedByName" label="实际审批人" width="100"><template #default="{ row }">{{ row.actedByName || '—' }}</template></el-table-column>
            <el-table-column prop="actedAt" label="审批时间" width="165"><template #default="{ row }">{{ row.actedAt || '—' }}</template></el-table-column>
            <el-table-column prop="opinion" label="审批意见" min-width="140" show-overflow-tooltip><template #default="{ row }">{{ row.opinion || '—' }}</template></el-table-column>
          </el-table>
        </template>
        <template v-if="transferDetail?.reassignLogs?.length">
          <h4 class="detail-section-title">改派记录</h4>
          <el-table :data="transferDetail.reassignLogs" border size="small">
            <el-table-column label="改派时间" width="165"><template #default="{ row }">{{ String(row.createdAt || '').replace('T', ' ').slice(0, 19) }}</template></el-table-column>
            <el-table-column prop="nodeName" label="节点名称" width="120" show-overflow-tooltip />
            <el-table-column prop="oldApprover" label="原审批人" width="130" show-overflow-tooltip />
            <el-table-column prop="newStaffName" label="新审批人" width="100" />
            <el-table-column prop="operatorName" label="操作人" width="100" />
            <el-table-column prop="remark" label="改派原因" min-width="160" show-overflow-tooltip />
          </el-table>
        </template>
        <div v-if="Number(transferDetail?.status) === 1" class="transfer-done-tip">
          审批已完成，调度流水已生成，调出/调入账户余额已更新，可在账户卡片直接查看最新余额，或点击下方按钮查看对应账户的调度流水。
        </div>
      </div>
      <template #footer>
        <el-button v-if="transferDetail?.outFlowId" @click="viewTransferAccountFlow(transferDetail.sourceAccountId)">查看调出账户流水</el-button>
        <el-button v-if="transferDetail?.inFlowId" type="primary" plain @click="viewTransferAccountFlow(transferDetail.targetAccountId)">查看调入账户流水</el-button>
        <el-button v-if="canApproveTransfer(transferDetail)" type="success" @click="approveTransfer(transferDetail)">通过</el-button>
        <el-button v-if="canApproveTransfer(transferDetail)" type="danger" @click="openTransferReject(transferDetail)">驳回</el-button>
        <el-button v-if="transferDetail?.canReassign" type="warning" plain @click="openTransferReassign(transferDetail)">改派</el-button>
        <el-button v-if="transferDetail?.canCancel" type="warning" plain @click="cancelTransfer(transferDetail)">撤回申请</el-button>
        <el-button v-if="transferDetail?.canResubmit" type="primary" @click="openTransferDialogForResubmit(transferDetail)">重新申请</el-button>
        <el-button @click="transferDetailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 改派调度申请当前审批人 -->
    <el-dialog v-model="transferReassignVisible" title="改派审批人" width="540px" destroy-on-close append-to-body>
      <p class="dialog-sub">改派仅调整当前调度单在途的当前审批节点，不修改审批流配置；改派后由新审批人继续处理。</p>
      <el-form label-width="90px">
        <el-form-item label="调度单">
          {{ transferReassignRow?.transferNo }}（当前节点：{{ transferReassignRow?.currentNodeName || '—' }}，当前审核人：{{ transferReassignRow?.currentApproverName || '—' }}）
        </el-form-item>
        <el-form-item label="新审批人" required>
          <el-input :model-value="transferReassignStaffName" readonly placeholder="点击选择人员" @click="transferReassignPickerVisible = true" />
        </el-form-item>
        <el-form-item label="改派原因">
          <el-input v-model="transferReassignRemark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="选填，如：原审批人出差" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferReassignVisible = false">取消</el-button>
        <el-button type="warning" :loading="transferActionLoading" @click="confirmTransferReassign">确认改派</el-button>
      </template>
    </el-dialog>

    <LookupPickerDialog
      v-model="transferReassignPickerVisible"
      title="选择新审批人"
      :rows="staffOptions"
      :columns="staffPickerColumns"
      :filters="staffPickerFilters"
      :selected-key="transferReassignStaffId"
      @confirm="selectTransferReassignStaff"
    />

    <!-- 驳回调度申请 -->
    <el-dialog v-model="transferRejectVisible" title="驳回调度申请" width="520px" destroy-on-close append-to-body>
      <el-form label-position="top">
        <el-form-item label="驳回原因" required>
          <el-input v-model="transferRejectReason" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请填写具体驳回原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferRejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="transferActionLoading" @click="confirmTransferReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 账户流水 -->
    <el-dialog
      v-model="flowDialogVisible"
      :title="'账户流水 · ' + (flowAccount?.accountName || '')"
      width="1020px"
      destroy-on-close
      append-to-body
    >
      <p class="dialog-sub">{{ flowAccountSub }}</p>
      <div class="flow-toolbar">
        <el-date-picker
          v-model="flowQuery.month"
          type="month"
          value-format="YYYY-MM"
          placeholder="全部月份"
          clearable
          style="width:140px"
          @change="searchFlows"
        />
        <el-select v-model="flowQuery.direction" clearable placeholder="全部类型" style="width:140px" @change="searchFlows">
          <el-option label="只看支出" value="expense" />
          <el-option label="只看收入" value="income" />
          <el-option label="只看账户调度" value="transfer" />
        </el-select>
        <el-select v-model="flowQuery.status" clearable placeholder="全部状态" style="width:130px" @change="searchFlows">
          <el-option label="待审核" :value="1" />
          <el-option label="已审核" :value="2" />
          <el-option label="作废" :value="3" />
        </el-select>
        <el-input
          v-model="flowQuery.keyword"
          clearable
          placeholder="搜索流水号 / 往来对象 / 来源单号 / 备注"
          style="width:260px"
          @keyup.enter="searchFlows"
          @clear="searchFlows"
        />
        <el-button type="primary" plain @click="searchFlows">查询</el-button>
        <el-button @click="resetFlowQuery">重置</el-button>
        <span class="flow-result-tip">{{ flowScopeText }}：支出 {{ money(flowTotals.expenseTotal) }} / 收入 {{ money(flowTotals.incomeTotal) }}<template v-if="Number(flowTotals.transferTotal)"> / 账户调度 {{ money(flowTotals.transferTotal) }}（不计收支）</template>（合计仅统计已审核流水）</span>
      </div>
      <el-table v-loading="flowLoading" :data="flowRows" border stripe empty-text="当前筛选条件下没有流水">
        <el-table-column prop="bizDate" label="业务日期" width="105" />
        <el-table-column prop="flowNo" label="流水单号" width="145" />
        <el-table-column label="收支" width="96">
          <template #default="{ row }">
            <el-tag v-if="Number(row.flowType) === 7" type="primary" effect="light">
              {{ Number(row.transferDir) === 1 ? '调度转入' : '调度转出' }}
            </el-tag>
            <el-tag v-else-if="isIncome(row)" type="success" effect="light">收入</el-tag>
            <el-tag v-else type="danger" effect="light">支出</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="95">
          <template #default="{ row }">{{ flowTypeLabel(row.flowType) }}</template>
        </el-table-column>
        <el-table-column prop="partnerName" label="往来对象" min-width="140" show-overflow-tooltip />
        <el-table-column prop="sourceNo" label="来源单号" width="140" show-overflow-tooltip />
        <el-table-column label="金额" width="130" align="right">
          <template #default="{ row }">
            <span :class="amountClass(row)">{{ amountText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
      </el-table>
      <div class="flow-pagination">
        <el-pagination
          v-model:current-page="flowQuery.current"
          :page-size="flowQuery.size"
          :total="flowTotal"
          layout="total, prev, pager, next"
          @current-change="loadFlows"
        />
      </div>
      <template #footer>
        <el-button @click="flowDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getStoredUser, hasPermission } from '../utils/auth'
import { PERMISSION_ACTION } from '../constants/business'
import { getSelectableCompanies } from '../utils/company'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import {
  getCompanyAccounts, createCompanyAccount, updateCompanyAccount, deleteCompanyAccount,
  getCompanyAccountFlows, getCompanyAccountManagerOptions, createAccountTransfer, getTransferFlowOptions, getAccountTransfers,
  getAccountTransferDetail, approveAccountTransfer, rejectAccountTransfer,
  resubmitAccountTransfer, reassignAccountTransfer, cancelAccountTransfer
} from '../api/companyAccounts'

const router = useRouter()
// 新增公司账户调用 POST /fin/company-accounts，资源归属公共账户页面。
const canAddAccount = computed(() => hasPermission('/public-accounts', PERMISSION_ACTION.ADD))
const canEditAccount = computed(() => hasPermission('/public-accounts', PERMISSION_ACTION.EDIT))
const canDeleteAccount = computed(() => hasPermission('/public-accounts', PERMISSION_ACTION.DELETE))
const storedUser = getStoredUser()
const loading = ref(false)
const saving = ref(false)
const accounts = ref([])
const staffOptions = ref([])
const lowBalanceThreshold = 5000
const currentUserName = getStoredUser()?.staffName || getStoredUser()?.name || getStoredUser()?.loginName || '当前登录人'

const now = new Date()
const currentMonth = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
const lastMonthDate = new Date(now.getFullYear(), now.getMonth() - 1, 1)
const lastMonth = `${lastMonthDate.getFullYear()}-${String(lastMonthDate.getMonth() + 1).padStart(2, '0')}`

const summary = computed(() => {
  const list = accounts.value
  return {
    totalBalance: list.reduce((sum, item) => sum + Number(item.currentBalance || 0), 0),
    activeCount: list.filter(item => Number(item.status) === 1).length,
    currentMonthExpense: list.reduce((sum, item) => sum + Number(item.currentMonthExpense || 0), 0),
    lastMonthExpense: list.reduce((sum, item) => sum + Number(item.lastMonthExpense || 0), 0),
    currentMonthIncome: list.reduce((sum, item) => sum + Number(item.currentMonthIncome || 0), 0)
  }
})

const accountTypeLabels = { 1: '银行账户', 2: '现金账户', 3: '微信账户', 4: '支付宝账户', 5: '其他虚拟账户' }
const bankTypeOptions = [{ value: 1, label: '银行账户' }]
const virtualTypeOptions = [
  { value: 2, label: '现金账户' },
  { value: 3, label: '微信账户' },
  { value: 4, label: '支付宝账户' },
  { value: 5, label: '其他虚拟账户' }
]

function money(value) {
  return '¥' + Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
function typeLabel(type) {
  return accountTypeLabels[Number(type)] || '其他虚拟账户'
}
function monthLabel(ym) {
  if (!ym) return ''
  const [y, m] = ym.split('-')
  return `${y}年${Number(m)}月`
}
function accountSub(acc) {
  if (Number(acc.accountForm) === 2) return `虚拟账户 · ${typeLabel(acc.accountType)}`
  return [acc.bankName, acc.branchName, typeLabel(acc.accountType)].filter(Boolean).join(' · ')
}
function accountNoLine(acc) {
  if (Number(acc.accountForm) === 2) {
    return acc.accountNo ? `账户编号：${acc.accountNo}` : '无银行卡号 / 开户行信息'
  }
  return acc.accountNo || '无银行卡号'
}
function staffLabel(staff) {
  return (staff.staffName || '') + (staff.staffCode ? '（' + staff.staffCode + '）' : '')
}

// 账户管理人员弹框选择：复用通用档案选择弹框，支持按姓名、工号、登录名模糊查询。
const staffPickerVisible = ref(false)
const staffPickerColumns = [
  { prop: 'staffCode', label: '工号', width: 120 },
  { prop: 'staffName', label: '姓名', width: 120 },
  { prop: 'loginName', label: '登录名', width: 140 },
  { prop: 'deptName', label: '所属部门', minWidth: 140 },
  { prop: 'phone', label: '电话', minWidth: 140 }
]
const staffPickerFilters = [
  {
    prop: 'keyword',
    label: '姓名/工号',
    placeholder: '输入姓名、工号或登录名模糊查询',
    accessor: row => [row.staffName, row.staffCode, row.loginName].filter(Boolean).join(' ')
  }
]
const managerDisplay = computed(() => {
  const staff = staffOptions.value.find(item => Number(item.id) === Number(accountForm.managerId))
  if (staff) return staffLabel(staff)
  return accountForm.managerId ? (accountForm.managerName || '') : ''
})
async function openStaffPicker() {
  await loadStaffOptions()
  staffPickerVisible.value = true
}
function selectManager(staff) {
  if (!staff) return
  accountForm.managerId = staff.id
  accountForm.managerName = staff.staffName || ''
}

async function load() {
  loading.value = true
  try {
    const response = await getCompanyAccounts()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载公共账户失败')
    accounts.value = response.data.data || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载公共账户失败')
  } finally {
    loading.value = false
  }
}

async function loadStaffOptions() {
  if (staffOptions.value.length) return
  try {
    const response = await getCompanyAccountManagerOptions()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载人员选项失败')
    staffOptions.value = (response.data?.data || []).filter(item => [1, 2].includes(Number(item.status)))
  } catch (error) {
    staffOptions.value = []
    ElMessage.error(error?.response?.data?.message || error.message || '加载人员选项失败')
  }
}

// ===== 新增 / 编辑账户 =====
const accountDialogVisible = ref(false)
const editingId = ref(null)
// 公共账户适用公司选项：0=通用（所有公司可用），其余为具体公司（非跨公司账号只能选本公司）
const accountCompanyOptions = computed(() => [
  { value: 0, label: '通用（所有公司可用）' },
  ...getSelectableCompanies(storedUser).map(item => ({ value: Number(item.id), label: item.name }))
])
const accountForm = reactive({
  accountForm: 1, accountType: 1, accountName: '', bankName: '', branchName: '', accountNo: '',
  managerId: null, managerName: '', openingBalance: 0, status: 1, isDefault: 0, effDate: '', remark: '',
  useCompanyId: 0
})
const isBankForm = computed(() => Number(accountForm.accountForm) === 1)
const typeOptions = computed(() => isBankForm.value ? bankTypeOptions : virtualTypeOptions)

function onFormChange() {
  if (isBankForm.value) {
    accountForm.accountType = 1
  } else if (Number(accountForm.accountType) === 1) {
    accountForm.accountType = 2
  }
}

async function openAccountDialog(acc = null) {
  await loadStaffOptions()
  editingId.value = acc ? acc.id : null
  const form = acc ? Number(acc.accountForm || (Number(acc.accountType) === 1 ? 1 : 2)) : 1
  Object.assign(accountForm, {
    accountForm: form,
    accountType: acc ? Number(acc.accountType || (form === 1 ? 1 : 2)) : 1,
    accountName: acc?.accountName || '',
    bankName: acc?.bankName || '',
    branchName: acc?.branchName || '',
    accountNo: acc?.accountNo || '',
    managerId: acc?.managerId || null,
    managerName: acc?.managerName || '',
    openingBalance: Number(acc?.openingBalance || 0),
    status: acc ? Number(acc.status) : 1,
    isDefault: acc ? Number(acc.isDefault) : 0,
    effDate: acc?.effDate || `${currentMonth}-01`,
    remark: acc?.remark || '',
    useCompanyId: Number(acc?.useCompanyId || 0)
  })
  accountDialogVisible.value = true
}

async function saveAccount() {
  if (!accountForm.accountName || !accountForm.accountName.trim()) {
    ElMessage.warning('请填写账户名称')
    return
  }
  if (isBankForm.value && (!accountForm.bankName?.trim() || !accountForm.accountNo?.trim())) {
    ElMessage.warning('银行账户需填写开户行和银行卡号')
    return
  }
  if (!accountForm.managerId) {
    ElMessage.warning('请选择账户管理人员')
    return
  }
  saving.value = true
  try {
    const payload = {
      accountForm: Number(accountForm.accountForm),
      accountType: Number(accountForm.accountType),
      accountName: accountForm.accountName.trim(),
      bankName: isBankForm.value ? accountForm.bankName.trim() : '',
      branchName: isBankForm.value ? (accountForm.branchName || '').trim() : '',
      accountNo: (accountForm.accountNo || '').trim(),
      managerId: accountForm.managerId,
      openingBalance: Number(accountForm.openingBalance || 0),
      status: Number(accountForm.status),
      isDefault: Number(accountForm.isDefault),
      effDate: accountForm.effDate || null,
      remark: accountForm.remark || '',
      useCompanyId: Number(accountForm.useCompanyId || 0)
    }
    const response = editingId.value
      ? await updateCompanyAccount(editingId.value, payload)
      : await createCompanyAccount(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存账户失败')
    ElMessage.success(editingId.value ? '账户已保存' : '账户已新增')
    accountDialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存账户失败')
  } finally {
    saving.value = false
  }
}

async function removeAccount(acc) {
  try {
    await ElMessageBox.confirm(`确认删除公共账户「${acc.accountName}」吗？已有流水的账户不能删除，只能停用。`, '删除账户', { type: 'warning' })
    const response = await deleteCompanyAccount(acc.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除账户失败')
    ElMessage.success('账户已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '删除账户失败')
    }
  }
}

// ===== 账户资金调度 =====
const transferDialogVisible = ref(false)
const transferSaving = ref(false)
const transferResubmitId = ref(null)
const transferFlowOptions = ref([])
const transferForm = reactive({
  targetAccountId: null, targetAccountName: '', targetBalance: 0, targetManagerName: '',
  sourceAccountId: null, amount: 0, transferDate: '', reason: '', flowId: null
})
const sourceAccountOptions = computed(() => accounts.value.filter(item =>
  Number(item.status) === 1 && Number(item.id) !== Number(transferForm.targetAccountId)))
const sourceAccount = computed(() => accounts.value.find(item => Number(item.id) === Number(transferForm.sourceAccountId)) || null)
const sourceBalance = computed(() => Number(sourceAccount.value?.currentBalance || 0))
const transferAfter = computed(() => Number((sourceBalance.value - Number(transferForm.amount || 0)).toFixed(2)))
const transferFlowNodes = computed(() => transferFlowOptions.value.find(item => Number(item.id) === Number(transferForm.flowId))?.nodes || [])

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

// 审批流节点展示：角色节点显示“节点名（角色：xx）”，人员节点显示“节点名（xx）”。
function flowNodeLabel(node) {
  if (Number(node.assignType) === 2) return node.nodeName + '（' + (node.staffName || '人员') + '）'
  return node.nodeName + '（角色：' + (node.roleName || '') + '）'
}

async function loadTransferFlowOptions() {
  try {
    const response = await getTransferFlowOptions()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '审批流加载失败')
    transferFlowOptions.value = response.data.data || []
  } catch (error) {
    transferFlowOptions.value = []
    ElMessage.error(error?.response?.data?.message || error.message || '审批流加载失败')
  }
}

function openTransferDialog(acc) {
  if (Number(acc.status) !== 1) {
    ElMessage.warning('停用账户不能申请资金调度')
    return
  }
  const sources = accounts.value.filter(item => Number(item.status) === 1 && Number(item.id) !== Number(acc.id))
  if (!sources.length) {
    ElMessage.warning('没有可用的其他公共账户作为调出账户')
    return
  }
  transferResubmitId.value = null
  transferFlowOptions.value = []
  Object.assign(transferForm, {
    targetAccountId: acc.id,
    targetAccountName: acc.accountName,
    targetBalance: Number(acc.currentBalance || 0),
    targetManagerName: acc.managerName || '',
    sourceAccountId: sources[0].id,
    amount: 0,
    transferDate: today(),
    reason: '',
    flowId: null
  })
  transferDialogVisible.value = true
  loadTransferFlowOptions().then(() => {
    if (transferFlowOptions.value.length === 1) transferForm.flowId = transferFlowOptions.value[0].id
  })
}

// 已驳回的调度申请重新申请：带出原申请内容，重新选择审批流后提交审批
async function openTransferDialogForResubmit(row) {
  const target = accounts.value.find(item => Number(item.id) === Number(row.targetAccountId))
  const sources = accounts.value.filter(item => Number(item.status) === 1 && Number(item.id) !== Number(row.targetAccountId))
  if (!target || !sources.length) {
    ElMessage.warning('账户信息已变化，请直接在账户卡片上重新申请调度')
    return
  }
  transferResubmitId.value = row.id
  transferFlowOptions.value = []
  Object.assign(transferForm, {
    targetAccountId: target.id,
    targetAccountName: target.accountName,
    targetBalance: Number(target.currentBalance || 0),
    targetManagerName: target.managerName || '',
    sourceAccountId: sources.some(item => Number(item.id) === Number(row.sourceAccountId)) ? row.sourceAccountId : sources[0].id,
    amount: Number(row.amount || 0),
    transferDate: row.transferDate || today(),
    reason: row.reason || '',
    flowId: null
  })
  transferDialogVisible.value = true
  await loadTransferFlowOptions()
  // 原审批流仍可用则默认选中，否则只有一个审批流时自动选中
  if (transferFlowOptions.value.some(item => Number(item.id) === Number(row.flowId))) {
    transferForm.flowId = row.flowId
  } else if (transferFlowOptions.value.length === 1) {
    transferForm.flowId = transferFlowOptions.value[0].id
  }
}

async function submitTransfer() {
  const amount = Number(transferForm.amount || 0)
  if (!transferForm.sourceAccountId) {
    ElMessage.warning('请选择调出账户')
    return
  }
  if (!(amount > 0)) {
    ElMessage.warning('请输入大于 0 的调度金额')
    return
  }
  if (!transferForm.flowId) {
    ElMessage.warning('请选择审批流')
    return
  }
  if (sourceBalance.value < amount) {
    ElMessage.warning('调出账户余额不足，请调整调度金额或更换调出账户')
    return
  }
  transferSaving.value = true
  try {
    const payload = {
      targetAccountId: transferForm.targetAccountId,
      sourceAccountId: transferForm.sourceAccountId,
      amount,
      transferDate: transferForm.transferDate || today(),
      reason: transferForm.reason,
      flowId: transferForm.flowId
    }
    const response = transferResubmitId.value
      ? await resubmitAccountTransfer(transferResubmitId.value, payload)
      : await createAccountTransfer(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '提交调度失败')
    ElMessage.success(transferResubmitId.value ? '调度申请已重新提交，等待审批' : '调度申请已提交，等待审批')
    transferDialogVisible.value = false
    await refreshAll()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '提交调度失败')
  } finally {
    transferSaving.value = false
  }
}

// ===== 调度申请记录与审批 =====
const transferRows = ref([])
const transferTotal = ref(0)
const transferCurrent = ref(1)
const transferSize = ref(10)
const transferLoading = ref(false)
const transferActionLoading = ref(false)
const transferScope = ref('all')
const transferQuery = reactive({ status: null, keyword: '' })
const transferDetailVisible = ref(false)
const transferDetailLoading = ref(false)
const transferDetail = ref(null)
const transferRejectVisible = ref(false)
const transferRejectReason = ref('')
const transferRejectTarget = ref(null)
// 改派当前调度单在途审批人（仅管理员可用）
const transferReassignVisible = ref(false)
const transferReassignRow = ref(null)
const transferReassignStaffId = ref(null)
const transferReassignStaffName = ref('')
const transferReassignRemark = ref('')
const transferReassignPickerVisible = ref(false)

function transferStatusLabel(status) {
  return { 0: '审批中', 1: '已完成', 2: '已驳回', 3: '已取消' }[Number(status)] || '—'
}
function transferStatusTag(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[Number(status)] || 'info'
}
function approvalStatusLabel(value) {
  return { 0: '待审批', 1: '已通过', 2: '已驳回', 3: '已终止' }[Number(value)] || '—'
}
function approvalTagType(value) {
  return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[Number(value)] || 'info'
}
// 调度申请被撤回时，未审批的节点展示为“已取消”
function approvalNodeLabel(row) {
  if (Number(row.status) === 0 && Number(transferDetail.value?.status) === 3) return '已取消'
  return approvalStatusLabel(row.status)
}
function approvalNodeTag(row) {
  if (Number(row.status) === 0 && Number(transferDetail.value?.status) === 3) return 'info'
  return approvalTagType(row.status)
}

// 当前登录账号必须是当前待审批节点的审批人，才显示通过/驳回操作
function canApproveTransfer(row) {
  if (!row?.canApprove) return false
  if (row.currentApproverId !== null && row.currentApproverId !== undefined) {
    return Boolean(storedUser?.id) && Number(storedUser.id) === Number(row.currentApproverId)
  }
  return true
}

async function loadTransfers() {
  transferLoading.value = true
  try {
    const params = { current: transferCurrent.value, size: transferSize.value, scope: transferScope.value }
    if (transferQuery.status !== null && transferQuery.status !== '' && transferQuery.status !== undefined) params.status = transferQuery.status
    if (transferQuery.keyword && transferQuery.keyword.trim()) params.keyword = transferQuery.keyword.trim()
    const response = await getAccountTransfers(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载调度申请失败')
    transferRows.value = response.data?.data?.records || []
    transferTotal.value = Number(response.data?.data?.total || 0)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载调度申请失败')
  } finally {
    transferLoading.value = false
  }
}

function searchTransfers() {
  transferCurrent.value = 1
  loadTransfers()
}

async function refreshAll() {
  await Promise.all([load(), loadTransfers()])
}

async function openTransferDetail(row) {
  transferDetailVisible.value = true
  transferDetailLoading.value = true
  transferDetail.value = null
  try {
    const response = await getAccountTransferDetail(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载调度进度失败')
    transferDetail.value = response.data.data
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载调度进度失败')
  } finally {
    transferDetailLoading.value = false
  }
}

async function reloadTransferDetail(id) {
  if (!transferDetailVisible.value || !id) return
  try {
    const response = await getAccountTransferDetail(id)
    if (response.data?.code === 0) transferDetail.value = response.data.data
  } catch {
    // 详情刷新失败不打断主流程
  }
}

async function approveTransfer(row) {
  try {
    const nodeText = row.currentNodeName ? `当前节点【${row.currentNodeName}】` : '当前节点'
    await ElMessageBox.confirm(`确认${nodeText}审核通过吗？全部节点通过后将生成调度流水并更新账户余额。`, '审核通过', { type: 'warning' })
    transferActionLoading.value = true
    const response = await approveAccountTransfer(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '审核失败')
    const result = response.data?.data
    ElMessage.success(Number(result?.status) === 1 ? '审核通过，已生成调度流水，账户余额已更新' : '当前节点审核通过，已流转至下一节点')
    await refreshAll()
    if (transferDetailVisible.value) await reloadTransferDetail(row.id)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '审核失败')
    }
  } finally {
    transferActionLoading.value = false
  }
}

function openTransferReject(row) {
  transferRejectTarget.value = row
  transferRejectReason.value = ''
  transferRejectVisible.value = true
}

async function confirmTransferReject() {
  if (!transferRejectReason.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  transferActionLoading.value = true
  try {
    const response = await rejectAccountTransfer(transferRejectTarget.value.id, { reason: transferRejectReason.value.trim() })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '驳回失败')
    ElMessage.success('调度申请已驳回')
    transferRejectVisible.value = false
    await refreshAll()
    if (transferDetailVisible.value) await reloadTransferDetail(transferRejectTarget.value.id)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '驳回失败')
  } finally {
    transferActionLoading.value = false
  }
}

async function openTransferReassign(row) {
  transferReassignRow.value = row
  transferReassignStaffId.value = null
  transferReassignStaffName.value = ''
  transferReassignRemark.value = ''
  transferReassignVisible.value = true
  await loadStaffOptions()
}

function selectTransferReassignStaff(staff) {
  if (!staff) return
  transferReassignStaffId.value = staff.id
  transferReassignStaffName.value = staff.staffName || ''
}

async function confirmTransferReassign() {
  if (!transferReassignStaffId.value) return ElMessage.warning('请选择新审批人')
  transferActionLoading.value = true
  try {
    const response = await reassignAccountTransfer(transferReassignRow.value.id, {
      staffId: transferReassignStaffId.value,
      remark: transferReassignRemark.value.trim() || null
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '改派失败')
    ElMessage.success('审批人已改派')
    transferReassignVisible.value = false
    await refreshAll()
    if (transferDetailVisible.value) await reloadTransferDetail(transferReassignRow.value.id)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '改派失败')
  } finally {
    transferActionLoading.value = false
  }
}

async function cancelTransfer(row) {
  try {
    await ElMessageBox.confirm('确认撤回该调度申请吗？撤回后不再进入审批。', '撤回申请', { type: 'warning' })
    transferActionLoading.value = true
    const response = await cancelAccountTransfer(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '撤回失败')
    ElMessage.success('调度申请已撤回')
    await refreshAll()
    if (transferDetailVisible.value) await reloadTransferDetail(row.id)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error.message || '撤回失败')
    }
  } finally {
    transferActionLoading.value = false
  }
}

// 审批完成后查看对应账户的调度流水
function viewTransferAccountFlow(accountId) {
  const acc = accounts.value.find(item => Number(item.id) === Number(accountId))
  if (!acc) {
    ElMessage.warning('账户不存在或已删除')
    return
  }
  transferDetailVisible.value = false
  openFlows(acc, '', 'transfer')
}

// ===== 账户流水弹窗 =====
const flowDialogVisible = ref(false)
const flowLoading = ref(false)
const flowAccount = ref(null)
const flowRows = ref([])
const flowTotal = ref(0)
const flowTotals = reactive({ incomeTotal: 0, expenseTotal: 0, transferTotal: 0 })
const flowQuery = reactive({ month: '', direction: '', status: '', keyword: '', current: 1, size: 10 })
const flowAccountSub = computed(() => {
  const acc = flowAccount.value
  if (!acc) return ''
  if (Number(acc.accountForm) === 2) {
    return `虚拟账户 · ${typeLabel(acc.accountType)} · ${acc.accountNo ? '账户编号：' + acc.accountNo : '无银行卡号 / 开户行信息'}`
  }
  return [acc.bankName, acc.branchName, acc.accountNo].filter(Boolean).join(' · ')
})
const flowScopeText = computed(() => {
  const dirText = { expense: '支出', income: '收入', transfer: '账户调度' }[flowQuery.direction] || '全部类型'
  const statusText = { 1: '待审核', 2: '已审核', 3: '作废' }[flowQuery.status] || '全部状态'
  return [flowQuery.month ? monthLabel(flowQuery.month) : '全部月份', dirText, statusText].join(' · ')
})

function openFlows(acc, month = '', direction = '') {
  flowAccount.value = acc
  flowQuery.month = month || ''
  flowQuery.direction = direction || ''
  flowQuery.status = ''
  flowQuery.keyword = ''
  flowQuery.current = 1
  flowDialogVisible.value = true
  loadFlows()
}

function searchFlows() {
  flowQuery.current = 1
  loadFlows()
}

function resetFlowQuery() {
  flowQuery.month = ''
  flowQuery.direction = ''
  flowQuery.status = ''
  flowQuery.keyword = ''
  flowQuery.current = 1
  loadFlows()
}

async function loadFlows() {
  if (!flowAccount.value) return
  flowLoading.value = true
  try {
    const params = { current: flowQuery.current, size: flowQuery.size }
    if (flowQuery.month) params.month = flowQuery.month
    if (flowQuery.direction) params.direction = flowQuery.direction
    if (flowQuery.status !== '' && flowQuery.status !== null && flowQuery.status !== undefined) params.status = flowQuery.status
    if (flowQuery.keyword && flowQuery.keyword.trim()) params.keyword = flowQuery.keyword.trim()
    const response = await getCompanyAccountFlows(flowAccount.value.id, params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询账户流水失败')
    const data = response.data.data || {}
    flowRows.value = data.records || []
    flowTotal.value = Number(data.total || 0)
    flowTotals.incomeTotal = Number(data.incomeTotal || 0)
    flowTotals.expenseTotal = Number(data.expenseTotal || 0)
    flowTotals.transferTotal = Number(data.transferTotal || 0)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询账户流水失败')
  } finally {
    flowLoading.value = false
  }
}

const flowTypeNames = { 1: '应收', 2: '应付', 3: '收款', 4: '付款', 5: '费用支出', 6: '其他收入', 7: '账户调度' }
function flowTypeLabel(value) {
  return flowTypeNames[Number(value)] || '—'
}
function isIncome(row) {
  return [3, 6].includes(Number(row.flowType))
}
function amountClass(row) {
  if (Number(row.flowType) === 7) return 'money-transfer'
  return isIncome(row) ? 'money-in' : 'money-out'
}
function amountText(row) {
  const amount = money(row.amount)
  if (Number(row.flowType) === 7) return Number(row.transferDir) === 1 ? '+' + amount : '-' + amount
  return isIncome(row) ? '+' + amount : '-' + amount
}
function statusLabel(status) {
  return { 1: '待审核', 2: '已审核', 3: '作废' }[Number(status)] || '—'
}
function statusTag(status) {
  return Number(status) === 2 ? 'success' : (Number(status) === 3 ? 'info' : 'warning')
}

function goFlows() {
  router.replace({ path: '/finance', query: { tab: 'finance-flows' } })
}

onMounted(refreshAll)
</script>

<style scoped>
.company-accounts-panel{display:flex;flex-direction:column;gap:14px}
.summary-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px}
.summary-card{background:#fff;border:1px solid var(--el-border-color-lighter);border-radius:10px;padding:14px 16px;display:flex;flex-direction:column;gap:6px}
.summary-label{color:var(--el-text-color-secondary);font-size:12px}
.summary-value{font-size:22px;font-weight:700;color:var(--el-text-color-primary);letter-spacing:.2px}
.summary-value.red{color:#e05252}
.summary-value.green{color:#0f9f6e}
.summary-sub{color:var(--el-text-color-placeholder);font-size:12px}
.section-head{display:flex;align-items:center;justify-content:space-between;margin-top:4px}
.section-title{font-size:15px;font-weight:600;margin-right:10px}
.section-sub{color:var(--el-text-color-secondary);font-size:12px}
.empty-card{padding:24px;text-align:center;color:var(--el-text-color-secondary);border:1px dashed var(--el-border-color);border-radius:10px}
.accounts-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px}
.account-card{background:#fff;border:1px solid var(--el-border-color-lighter);border-radius:12px;box-shadow:0 4px 16px rgba(31,45,61,.05);overflow:hidden}
.account-card.disabled{opacity:.72}
.account-main{padding:16px 18px 12px}
.account-top{display:flex;justify-content:space-between;gap:12px}
.account-info{min-width:0}
.account-name{font-size:16px;font-weight:700;margin-bottom:4px;color:var(--el-text-color-primary)}
.account-bank{color:var(--el-text-color-secondary);font-size:12px;line-height:1.6}
.manager-line{margin-top:4px}
.account-no{margin-top:8px;font-family:ui-monospace,Consolas,monospace;color:#516173;font-size:13px;letter-spacing:.5px;word-break:break-all}
.tags{display:flex;gap:6px;align-items:flex-start;flex-shrink:0}
.tag{display:inline-block;padding:2px 7px;border-radius:5px;font-size:11px;line-height:18px}
.tag.blue{color:#2563eb;background:#eff5ff}
.tag.green{color:#0f9f6e;background:#edf9f4}
.tag.gray{color:#738195;background:#f0f3f7}
.balance-row{margin-top:12px;padding:10px 12px;border-radius:9px;background:#f7faff;border:1px solid #e8f0fb;display:flex;align-items:center;justify-content:space-between;gap:12px}
.balance-label{color:#6e7f94;font-size:12px;margin-bottom:3px}
.balance-value{font-size:22px;font-weight:700;color:#1f3a5f;letter-spacing:.2px}
.balance-meta{text-align:right;color:#8090a3;font-size:12px;line-height:1.7}
.low-balance-tip{color:#d98b1f;font-size:11px}
.account-stats{display:grid;grid-template-columns:repeat(3,1fr);border-top:1px solid var(--el-border-color-lighter)}
.stat-cell{padding:10px 14px 10px 18px;border-right:1px solid var(--el-border-color-lighter)}
.stat-cell:last-child{border-right:0}
.stat-cell.clickable{cursor:pointer;transition:background .15s}
.stat-cell.clickable:hover{background:#f7faff}
.stat-label{color:var(--el-text-color-secondary);font-size:12px;margin-bottom:4px}
.stat-value{font-size:17px;font-weight:700}
.stat-value.expense{color:#e05252}
.stat-value.income{color:#0f9f6e}
.stat-hint{margin-top:3px;color:#9aa7b7;font-size:11px}
.account-foot{display:flex;justify-content:space-between;align-items:center;padding:8px 14px;border-top:1px solid var(--el-border-color-lighter);background:#fbfcfe}
.account-remark{color:#98a4b5;font-size:12px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:55%}
.account-ops{display:flex;gap:2px;flex-wrap:wrap}
.account-tip{color:var(--el-text-color-secondary);font-size:12px;line-height:1.7}
.dialog-sub{margin:0 0 12px;color:var(--el-text-color-secondary);font-size:12px}
.picker-field{display:flex;gap:8px;width:100%}
.picker-field .el-input{flex:1}
.transfer-tip{margin-top:10px;padding:10px 12px;border-radius:8px;background:#fff8e8;border:1px solid #f5dfb5;color:#8a651d;font-size:12px;line-height:1.65}
.transfer-tip.danger{background:#fff1f0;border-color:#f6c6c6;color:#c0392b}
.flow-toolbar{display:flex;flex-wrap:wrap;gap:10px;align-items:center;margin-bottom:12px}
.flow-result-tip{color:var(--el-text-color-secondary);font-size:12px;margin-left:auto}
.flow-pagination{display:flex;justify-content:flex-end;margin-top:12px}
.money-in{color:#0f9f6e;font-weight:600}
.money-out{color:#e05252;font-weight:600}
.money-transfer{color:#3a6fc4;font-weight:600}
.transfer-section-head{margin-top:8px;flex-wrap:wrap;gap:10px}
.transfer-toolbar{display:flex;flex-wrap:wrap;gap:8px;align-items:center}
.transfer-actions{display:flex;flex-wrap:wrap;justify-content:center;gap:2px 6px}
.flow-node-preview{display:flex;flex-wrap:wrap;align-items:center;gap:4px 6px}
.flow-node-chip{padding:2px 8px;border-radius:4px;font-size:12px;line-height:20px;background:var(--el-color-primary-light-9);color:var(--el-color-primary);border:1px solid var(--el-color-primary-light-7)}
.flow-node-arrow{color:var(--el-text-color-secondary);font-size:13px}
.detail-section-title{margin:18px 0 10px;color:var(--ct-navy);font-size:14px}
.config-tip{margin-bottom:12px}
.current-approver{color:var(--el-text-color-secondary);font-size:12px}
.reject-text{color:#e05252}
.transfer-done-tip{margin-top:14px;padding:10px 12px;border-radius:8px;background:#edf9f4;border:1px solid #bfe8d7;color:#0f7a5c;font-size:12px;line-height:1.7}
@media (max-width:1100px){.summary-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.accounts-grid{grid-template-columns:1fr}}
</style>
