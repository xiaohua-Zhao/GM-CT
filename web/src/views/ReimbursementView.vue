<template>
  <section class="content-panel reimbursement-panel">
    <div class="panel-heading">
      <div>
        <h3>报账管理</h3>
        <p>提交报账申请并选择审批流，递交后按审批流节点逐级审批；全部节点通过后由财务主管确认并生成付款流水。</p>
      </div>
      <div class="panel-heading-actions">
        <el-button v-if="canAdd" type="primary" @click="openCreate">新增报账单</el-button>
      </div>
    </div>

    <div class="table-toolbar">
      <el-input v-model="query.keyword" class="search-input" clearable placeholder="搜索报账单号、事项、事由、报账人" @keyup.enter="search" />
      <el-select v-model="query.status" clearable placeholder="状态" style="width: 140px" @change="search">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="query.reimburseType" clearable placeholder="报销类型" style="width: 140px" @change="search">
        <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-input v-model="query.relatedNo" clearable placeholder="关联订单/单据号" style="width: 170px" @keyup.enter="search" @clear="search" />
      <el-date-picker v-model="query.dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="报账开始日期" end-placeholder="报账结束日期" style="width: 250px" @change="search" />
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <div class="table-toolbar-actions"><span class="record-count">共 {{ total }} 条</span></div>
    </div>

    <el-table v-loading="loading" :data="rows" row-key="id" border stripe :empty-text="emptyText">
      <el-table-column prop="reimburseNo" label="报账单号" width="145" />
      <el-table-column label="报销类型" width="115">
        <template #default="{ row }">{{ typeLabel(row.reimburseType) }}</template>
      </el-table-column>
      <el-table-column prop="item" label="报销事项" min-width="170" show-overflow-tooltip />
      <el-table-column prop="applicantName" label="报账人" width="95" />
      <el-table-column label="金额" width="110" align="right">
        <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="fillDate" label="填写日期" width="115" />
      <el-table-column prop="flowName" label="审批流" width="130" show-overflow-tooltip>
        <template #default="{ row }">{{ row.flowName || '旧固定流程' }}</template>
      </el-table-column>
      <el-table-column label="当前节点" width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ row.currentNodeName || (row.status === 30 ? '财务审核' : '—') }}</template>
      </el-table-column>
      <el-table-column prop="relationSummary" label="关联单据" min-width="150" show-overflow-tooltip />
      <el-table-column label="附件" width="70" align="center">
        <template #default="{ row }">{{ row.attachCount || 0 }}</template>
      </el-table-column>
      <el-table-column label="状态" width="125">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" effect="light">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="560" align="center">
        <template #default="{ row }">
          <div class="reimbursement-actions">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.canEdit" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.canDelete" link type="danger" @click="removeRow(row)">删除</el-button>
            <el-button v-if="row.canSubmit" link type="success" @click="submitRow(row)">
              {{ row.status === 10 ? '递交审核' : '重新递交' }}
            </el-button>
            <el-button v-if="isRowApprover(row)" link type="success" @click="approveRow(row)">
              {{ row.flowId ? '通过' : (row.status === 20 ? '通过审核' : '通过') }}
            </el-button>
            <el-button v-if="isRowApprover(row)" link type="danger" @click="openReject(row)">驳回</el-button>
            <el-button v-if="row.canReassign" link type="warning" @click="openReassign(row)">改派</el-button>
            <el-button v-if="row.canReimburse" link type="primary" @click="openReimburse(row)">生成流水</el-button>
            <el-button v-if="row.paymentFlowId && row.paymentFlowNo" link type="primary" @click="openFlowDetail(row)">查看流水</el-button>
            <el-button v-if="row.canViewAttachments" link type="primary" @click="openAttachments(row)">附件</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
      layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50, 100]" :total="total"
      @current-change="load" @size-change="search" />

    <el-dialog v-model="formVisible" :title="editingId ? '编辑报账单' : '新增报账单'" width="820px" top="5vh" destroy-on-close>
      <p class="form-hint">带 * 的字段为必填项，递交审核前必须至少上传一张发票或账单附件；递交后按所选审批流的节点逐级审批。</p>
      <el-alert v-if="!flowOptions.length" type="warning" :closable="false" show-icon class="config-tip"
        title="暂无可用的报账审批流，请先到“基础信息管理 → 审批流配置”新增并启动使用类型为“报账”的审批流" />
      <el-form :model="form" label-width="95px">
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="报销类型" required>
              <el-select v-model="form.reimburseType" placeholder="请选择报销类型" style="width: 100%">
                <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报销金额" required>
              <el-input-number v-model="form.amount" :min="0.01" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="填写日期" required>
              <el-date-picker v-model="form.fillDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报账人">
              <el-input v-model="form.applicantName" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审批流" required>
              <el-select v-model="form.flowId" placeholder="请选择报账审批流" style="width: 100%">
                <el-option v-for="item in flowOptions" :key="item.id" :label="item.flowName" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报销事项" required>
              <el-input v-model="form.item" maxlength="200" placeholder="例如：上海出差住宿费" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="selectedFlowNodes.length" label="审批节点">
          <div class="flow-node-preview">
            <template v-for="(node, index) in selectedFlowNodes" :key="node.id || index">
              <span class="flow-node-chip">{{ nodeLabel(node) }}</span>
              <span v-if="index < selectedFlowNodes.length - 1" class="flow-node-arrow">→</span>
            </template>
          </div>
        </el-form-item>
        <el-form-item label="报销事由" required>
          <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="说明本次报销的详细事由" />
        </el-form-item>
        <el-form-item label="关联单据">
          <div class="relation-box">
            <el-input :model-value="relationDisplay" disabled placeholder="请选择关联单据" />
            <el-button type="primary" plain @click="openRelationDialog">选择单据</el-button>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="relationDialogVisible" title="选择关联单据" width="860px" top="7vh" destroy-on-close>
      <div class="relation-toolbar">
        <el-radio-group v-model="relationType" @change="queryRelationOptions">
          <el-radio-button v-for="item in relationTypeOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio-button>
        </el-radio-group>
        <el-input v-model="relationKeyword" clearable placeholder="按单号或名称查询" style="width: 240px" @keyup.enter="queryRelationOptions" />
        <el-button type="primary" plain @click="queryRelationOptions">查询</el-button>
      </div>
      <el-table v-loading="relationLoading" :data="relationOptions" border height="420" empty-text="暂无关联单据">
        <el-table-column width="52" align="center">
          <template #default="{ row }">
            <el-checkbox :model-value="isRelationSelected(row)" @change="value => toggleRelation(row, value)" />
          </template>
        </el-table-column>
        <el-table-column prop="code" label="单号" width="160" />
        <el-table-column prop="name" label="名称" min-width="180" />
        <el-table-column prop="extra" label="说明" min-width="180" />
      </el-table>
      <template #footer>
        <span class="relation-count">已选择 {{ relationDraft.length }} 张单据</span>
        <el-button @click="relationDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmRelations">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="attachmentDialogVisible" title="报账附件" width="900px" top="6vh" destroy-on-close>
      <div v-if="attachmentRow && attachmentRow.canEdit" class="attachment-toolbar">
        <span class="attachment-type-label">附件类型</span>
        <el-select v-model="attachmentCategory" style="width: 160px">
          <el-option v-for="item in attachCategoryOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <input ref="attachmentInputRef" type="file" multiple style="display: none" @change="onAttachmentFilesChange" />
        <el-button type="primary" plain @click="attachmentInputRef?.click()">新增附件</el-button>
        <span v-if="attachmentFiles.length">已选择 {{ attachmentFiles.length }} 个文件</span>
        <el-button type="primary" :loading="uploading" :disabled="!attachmentFiles.length" @click="uploadSelectedAttachments">上传附件</el-button>
      </div>
      <div v-else-if="attachmentRow" class="form-hint">当前报账单仅可查看附件。</div>
      <el-table :data="attachments" border stripe empty-text="暂无附件" height="430">
        <el-table-column prop="category" label="附件类型" width="130" />
        <el-table-column prop="fileName" label="文件名" min-width="240" />
        <el-table-column label="大小" width="110">
          <template #default="{ row }">{{ formatFileSize(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="uploadTime" label="上传时间" width="170" />
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <a v-if="row.fileUrl" :href="row.fileUrl" target="_blank">查看</a>
            <el-button v-if="attachmentRow?.canEdit" link type="danger" @click="removeAttachment(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer><el-button @click="attachmentDialogVisible = false">关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="报账单详情" width="940px" top="5vh" destroy-on-close>
      <div v-loading="detailLoading">
        <el-descriptions v-if="detail" :column="2" border>
          <el-descriptions-item label="报账单号">{{ detail.reimburseNo }}</el-descriptions-item>
          <el-descriptions-item label="状态"><el-tag :type="statusTagType(detail.status)">{{ statusLabel(detail.status) }}</el-tag></el-descriptions-item>
          <el-descriptions-item label="报销类型">{{ typeLabel(detail.reimburseType) }}</el-descriptions-item>
          <el-descriptions-item label="金额">{{ formatMoney(detail.amount) }}</el-descriptions-item>
          <el-descriptions-item label="填写日期">{{ detail.fillDate }}</el-descriptions-item>
          <el-descriptions-item label="报账人">{{ detail.applicantName }}</el-descriptions-item>
          <el-descriptions-item label="审批流">{{ detail.flowName || '旧固定流程' }}</el-descriptions-item>
          <el-descriptions-item label="当前节点">{{ detail.currentNodeName || '—' }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.flowId === null || detail.flowId === undefined" label="上级审核人">{{ detail.supervisorName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="报销事项" :span="2">{{ detail.item }}</el-descriptions-item>
          <el-descriptions-item label="报销事由" :span="2">{{ detail.reason }}</el-descriptions-item>
          <el-descriptions-item label="关联单据" :span="2">{{ detail.relationSummary || '—' }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.paymentFlowNo" label="付款流水" :span="2">{{ detail.paymentFlowNo }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.rejectReason" label="驳回原因" :span="2">{{ detail.rejectReason }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.remark || '—' }}</el-descriptions-item>
        </el-descriptions>
        <template v-if="detail?.approvals?.length">
          <h4 class="detail-section-title">审批节点</h4>
          <el-table :data="detail.approvals" border size="small">
            <el-table-column label="顺序" width="60" align="center"><template #default="{ row }">{{ row.seqNo }}</template></el-table-column>
            <el-table-column prop="nodeName" label="节点名称" width="130" show-overflow-tooltip />
            <el-table-column label="审批人" min-width="150">
              <template #default="{ row }">
                {{ row.assignType === 2 ? '人员：' + (row.staffName || '—') : '角色：' + (row.roleName || '—') }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="approvalTagType(row.status)" effect="light" size="small">{{ approvalStatusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="actedByName" label="实际审批人" width="100"><template #default="{ row }">{{ row.actedByName || '—' }}</template></el-table-column>
            <el-table-column prop="actedAt" label="审批时间" width="165"><template #default="{ row }">{{ row.actedAt || '—' }}</template></el-table-column>
            <el-table-column prop="opinion" label="审批意见" min-width="140" show-overflow-tooltip><template #default="{ row }">{{ row.opinion || '—' }}</template></el-table-column>
          </el-table>
        </template>
        <h4 class="detail-section-title">审批记录</h4>
        <el-table :data="detail?.logs || []" border size="small" empty-text="暂无审批记录">
          <el-table-column label="时间" width="170"><template #default="{ row }">{{ row.actedAt }}</template></el-table-column>
          <el-table-column label="操作人" width="120"><template #default="{ row }">{{ row.operatorName }}</template></el-table-column>
          <el-table-column label="动作" width="130"><template #default="{ row }">{{ actionLabel(row.actionCode) }}</template></el-table-column>
          <el-table-column prop="opinion" label="说明" min-width="260" />
        </el-table>
        <h4 class="detail-section-title">附件</h4>
        <el-table :data="detail?.attachments || []" border size="small" empty-text="暂无附件">
          <el-table-column prop="category" label="附件类型" width="130" />
          <el-table-column prop="fileName" label="文件名" min-width="260" />
          <el-table-column label="操作" width="100"><template #default="{ row }"><a v-if="row.fileUrl" :href="row.fileUrl" target="_blank">查看</a></template></el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <el-dialog v-model="rejectVisible" title="驳回报账单" width="520px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="驳回原因" required>
          <el-input v-model="rejectReason" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请填写具体驳回原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="actionLoading" @click="confirmReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reimburseVisible" title="生成付款流水" width="560px" destroy-on-close>
      <p class="form-hint">该报账单已审核通过，确认后将生成一条付款流水并写入资金流水，报账单状态变为“已报销”。</p>
      <el-form label-width="90px">
        <el-form-item label="报销日期">
          <el-date-picker v-model="paymentForm.reimbursedAt" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="付款方式">
          <el-select v-model="paymentForm.payMethod" style="width: 100%">
            <el-option v-for="item in payMethodOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="付款账户" required>
          <el-select v-model="paymentForm.accountId" filterable placeholder="请选择公共账户" style="width: 100%">
            <el-option v-for="item in banks" :key="item.id" :label="bankLabel(item)" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="paymentForm.remark" type="textarea" :rows="2" maxlength="200" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reimburseVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="confirmReimburse">确认生成流水</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reassignVisible" title="改派审批人" width="520px" destroy-on-close>
      <p class="form-hint">改派仅调整当前单据在途的当前审批节点，不修改审批流配置；改派后由新审批人继续处理。</p>
      <el-form label-width="90px">
        <el-form-item label="报账单">
          {{ reassignRow?.reimburseNo }}（当前节点：{{ reassignRow?.currentNodeName || '—' }}，当前审核人：{{ reassignRow?.currentApproverName || '—' }}）
        </el-form-item>
        <el-form-item label="新审批人" required>
          <el-input :model-value="reassignStaffName" readonly placeholder="点击选择人员" @click="reassignPickerVisible = true" />
        </el-form-item>
        <el-form-item label="改派原因">
          <el-input v-model="reassignRemark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="选填，如：原审批人出差" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reassignVisible = false">取消</el-button>
        <el-button type="warning" :loading="actionLoading" @click="confirmReassign">确认改派</el-button>
      </template>
    </el-dialog>

    <LookupPickerDialog
      v-model="reassignPickerVisible"
      title="选择新审批人"
      :rows="reassignStaffs"
      :columns="reassignColumns"
      :filters="reassignFilters"
      :selected-key="reassignStaffId"
      @confirm="selectReassignStaff"
    />

    <FinFlowDetailDialog v-model="flowDetailVisible" :target="flowTarget" :fetch-url="flowTarget?.fetchUrl || ''" />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { uploadAttachment } from '../api/system'
import { getCompanyAccountOptions } from '../api/companyAccounts'
import { getApprovalFlowOptions } from '../api/approvalFlows'
import { getStoredUser, hasPermission } from '../utils/auth'
import { enumOptions, dictOptions } from '../utils/options'
import FinFlowDetailDialog from '../components/FinFlowDetailDialog.vue'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import { PERMISSION_ACTION, REIMBURSE_ATTACH_CATEGORIES } from '../constants/business'
import {
  getReimbursements, getReimbursementInit, getReimbursementDetail, createReimbursement,
  updateReimbursement, deleteReimbursement, submitReimbursement, approveReimbursement,
  rejectReimbursement, reassignReimbursement, confirmReimbursement, getReimbursementAttachments,
  saveReimbursementAttachments, deleteReimbursementAttachment, getReimbursementRelationOptions,
  getReimbursementFlowOptions
} from '../api/reimbursements'

const loading = ref(false)
const saving = ref(false)
const actionLoading = ref(false)
const uploading = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const query = reactive({ keyword: '', status: null, reimburseType: null, relatedNo: '', dateRange: [] })
// 报账单管理在左侧独立菜单和财务工作区各有一个入口，任一入口有新增权限即可新增。
const canAdd = computed(() => hasPermission('/finance?tab=finance-reimbursements', PERMISSION_ACTION.ADD)
  || hasPermission('/finance-reimbursements', PERMISSION_ACTION.ADD))
const emptyText = computed(() => (String(query.keyword || '').trim() || query.status || query.reimburseType || String(query.relatedNo || '').trim() || (query.dateRange && query.dateRange.length))
  ? '没有符合条件的报账单，可调整筛选或点击「重置」'
  : '暂无报账数据')
const flowOptions = ref([])
const banks = ref([])
const statusOptions = computed(() => enumOptions('REIMBURSE_STATUS'))
const typeOptions = computed(() => dictOptions('REIMBURSE_TYPE'))
const payMethodOptions = computed(() => dictOptions('PAY_METHOD'))
const relationTypeOptions = [
  { value: 1, label: '订单' }, { value: 2, label: '采购单' }, { value: 3, label: '其他事项' }
]
const formVisible = ref(false)
const editingId = ref(null)
const form = reactive({ reimburseType: null, amount: null, fillDate: '', applicantName: '', flowId: null, item: '', reason: '', remark: '', relations: [] })
const relationDialogVisible = ref(false)
const relationType = ref(1)
const relationKeyword = ref('')
const relationOptions = ref([])
const relationDraft = ref([])
const relationLoading = ref(false)
const attachmentDialogVisible = ref(false)
const attachmentRow = ref(null)
const attachments = ref([])
const attachmentFiles = ref([])
const attachmentInputRef = ref(null)
const attachmentCategory = ref(REIMBURSE_ATTACH_CATEGORIES[0])
const attachCategoryOptions = REIMBURSE_ATTACH_CATEGORIES
const detailVisible = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const rejectVisible = ref(false)
const rejectRow = ref(null)
const rejectReason = ref('')
const reassignVisible = ref(false)
const reassignRow = ref(null)
const reassignStaffId = ref(null)
const reassignStaffName = ref('')
const reassignRemark = ref('')
const reassignStaffs = ref([])
const reassignPickerVisible = ref(false)
const reassignColumns = [
  { prop: 'staffCode', label: '工号', width: 110 },
  { prop: 'staffName', label: '姓名', width: 110 },
  { prop: 'loginName', label: '登录名', width: 140 },
  { prop: 'deptName', label: '所属部门', minWidth: 140 }
]
const reassignFilters = [
  {
    prop: 'keyword',
    label: '姓名/工号/登录名',
    placeholder: '输入姓名、工号或登录名模糊查询',
    accessor: row => [row.staffName, row.staffCode, row.loginName].filter(Boolean).join(' ')
  }
]
const reimburseVisible = ref(false)
const reimburseRow = ref(null)
const paymentForm = reactive({ reimbursedAt: '', payMethod: 1, accountId: null, remark: '' })
const flowDetailVisible = ref(false)
const flowTarget = ref(null)

function localDate() {
  const date = new Date()
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

function formatMoney(value) {
  return value === null || value === undefined ? '—' : '¥' + Number(value).toFixed(2)
}

function formatFileSize(value) {
  const size = Number(value || 0)
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(1) + ' KB'
  return (size / 1024 / 1024).toFixed(1) + ' MB'
}

function statusLabel(value) {
  return statusOptions.value.find(item => String(item.value) === String(value))?.label || value || '—'
}

function typeLabel(value) {
  return typeOptions.value.find(item => String(item.value) === String(value))?.label || value || '—'
}

function statusTagType(value) {
  return { 10: 'info', 20: 'warning', 25: 'danger', 30: 'warning', 40: 'success', 50: 'success' }[Number(value)] || 'info'
}

function bankLabel(item) {
  return (item?.accountName || '') + (item?.accountNo ? ' · ' + String(item.accountNo).slice(-4) : '') + (Number(item?.isDefault) === 1 ? '（默认）' : '')
}

// 审批流节点展示：角色节点显示“节点名（角色）”，人员节点显示“节点名（人员）”。
function nodeLabel(node) {
  if (Number(node.assignType) === 2) return node.nodeName + '（' + (node.staffName || '人员') + '）'
  return node.nodeName + '（角色：' + (node.roleName || '') + '）'
}

const selectedFlowNodes = computed(() => flowOptions.value.find(item => item.id === form.flowId)?.nodes || [])

function approvalStatusLabel(value) {
  return { 0: '待审批', 1: '已通过', 2: '已驳回', 3: '已终止' }[Number(value)] || '—'
}

function approvalTagType(value) {
  return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[Number(value)] || 'info'
}

async function loadFlowOptions() {
  try {
    const response = await getReimbursementFlowOptions()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '审批流加载失败')
    flowOptions.value = response.data.data || []
  } catch (error) {
    flowOptions.value = []
    ElMessage.error(error?.response?.data?.message || error.message || '审批流加载失败')
  }
}

function relationTypeLabel(value) {
  return relationTypeOptions.find(item => item.value === Number(value))?.label || '单据'
}

// 关联单据文本框展示：已选单据按“类型：单号 名称”拼接。
const relationDisplay = computed(() => form.relations
  .map(item => `${relationTypeLabel(item.relatedType)}：${item.relatedNo || ''}${item.relatedName ? ' ' + item.relatedName : ''}`.trim())
  .join('；'))

function actionLabel(code) {
  return {
    CREATE: '创建', EDIT: '编辑', SUBMIT: '递交审核', SUPERVISOR_APPROVE: '上级审核通过',
    FINANCE_APPROVE: '财务终审通过', APPROVE: '审批通过', REJECT: '驳回', REIMBURSE: '生成付款流水',
    UPLOAD: '上传附件', DELETE: '删除', REASSIGN: '改派审批人'
  }[code] || code
}

// 候选项用 id、已保存关系用 relatedId，统一取两者的主键值，避免 key 都是 undefined 导致全选。
function relationKey(item) {
  return `${item.relatedType ?? relationType.value}:${item.relatedId ?? item.id}`
}

async function load() {
  loading.value = true
  try {
    const response = await getReimbursements({
      current: current.value, size: size.value, keyword: query.keyword || undefined,
      status: query.status || undefined, reimburseType: query.reimburseType || undefined,
      relatedNo: String(query.relatedNo || '').trim() || undefined,
      dateFrom: query.dateRange?.[0] || undefined,
      dateTo: query.dateRange?.[1] || undefined
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '报账单查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '报账单查询失败')
  } finally {
    loading.value = false
  }
}

function search() {
  current.value = 1
  load()
}

function resetSearch() {
  query.keyword = ''
  query.status = null
  query.reimburseType = null
  query.relatedNo = ''
  query.dateRange = []
  current.value = 1
  load()
}

async function openCreate() {
  try {
    const [response] = await Promise.all([getReimbursementInit(), loadFlowOptions()])
    if (response.data?.code !== 0) throw new Error(response.data?.message || '初始化失败')
    const init = response.data.data || {}
    editingId.value = null
    Object.assign(form, {
      reimburseType: null, amount: null, fillDate: localDate(), applicantName: init.applicantName || '',
      flowId: flowOptions.value.length === 1 ? flowOptions.value[0].id : null,
      item: '', reason: '', remark: '', relations: []
    })
    formVisible.value = true
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '初始化失败')
  }
}

async function openEdit(row) {
  try {
    const [response] = await Promise.all([getReimbursementDetail(row.id), loadFlowOptions()])
    if (response.data?.code !== 0) throw new Error(response.data?.message || '报账详情加载失败')
    const data = response.data.data
    // 编辑时若原审批流已停用，仍保留原选项用于展示，但不能提交，需重新选择已启动的审批流。
    const options = [...flowOptions.value]
    if (data.flowId && !options.some(item => item.id === data.flowId)) {
      options.unshift({ id: data.flowId, flowName: data.flowName || '原审批流（已停用）', nodes: data.approvals || [] })
    }
    flowOptions.value = options
    editingId.value = row.id
    Object.assign(form, {
      reimburseType: data.reimburseType, amount: Number(data.amount), fillDate: data.fillDate,
      applicantName: data.applicantName, flowId: data.flowId || null, item: data.item,
      reason: data.reason, remark: data.remark || '', relations: (data.relations || []).map(item => ({ ...item }))
    })
    formVisible.value = true
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '报账详情加载失败')
  }
}

function validateForm() {
  if (!form.reimburseType) return '请选择报销类型'
  if (!form.amount || Number(form.amount) <= 0) return '报销金额必须大于0'
  if (!form.fillDate) return '请选择填写日期'
  if (!form.flowId) return '请选择审批流'
  if (!form.item?.trim()) return '请填写报销事项'
  if (!form.reason?.trim()) return '请填写报销事由'
  return ''
}

async function saveForm() {
  const errorText = validateForm()
  if (errorText) return ElMessage.warning(errorText)
  saving.value = true
  try {
    const payload = {
      reimburseType: form.reimburseType, amount: form.amount, fillDate: form.fillDate,
      item: form.item, reason: form.reason, flowId: form.flowId, remark: form.remark,
      relations: form.relations.map(item => ({ relatedType: item.relatedType, relatedId: item.relatedId }))
    }
    const response = editingId.value ? await updateReimbursement(editingId.value, payload) : await createReimbursement(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success(editingId.value ? '报账单已修改' : '报账单已创建')
    formVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function submitRow(row) {
  try {
    const flowTip = row.flowName ? `按审批流【${row.flowName}】` : ''
    await ElMessageBox.confirm(`确认${flowTip}递交审核吗？递交后将由审批流第一个节点开始审批。`, '递交审核', { type: 'warning' })
    const response = await submitReimbursement(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '递交失败')
    ElMessage.success('报账单已递交审核')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '递交失败')
  }
}

// 当前登录账号必须与当前待审批节点的审批人一致，才显示通过/驳回操作。
function isRowApprover(row) {
  if (!row?.canApprove) return false
  // 按人员节点：节点指定了审批人ID时，前端再按当前登录账号ID兜底校验一次
  if (row.currentApproverId !== null && row.currentApproverId !== undefined) {
    const user = getStoredUser()
    return Boolean(user?.id) && Number(user.id) === Number(row.currentApproverId)
  }
  return true
}

// 审批人校验不通过时的提示文案。
function approverBlockMessage(row) {
  if (isRowApprover(row)) return ''
  return `当前审核人为${row?.currentApproverName || row?.currentNodeName || ''}您不可以审核！`
}

async function approveRow(row) {
  const blocked = approverBlockMessage(row)
  if (blocked) return ElMessage.warning(blocked)
  try {
    let text
    if (row.flowId) {
      text = `确认当前审批节点【${row.currentNodeName || ''}】审核通过吗？`
      if (Number(row.currentSeq) > 0 && row.flowName) text = `确认审批流【${row.flowName}】当前节点【${row.currentNodeName || ''}】审核通过吗？`
    } else {
      text = row.status === 20 ? '确认上级审核通过吗？通过后将进入财务主管终审。' : '确认财务终审通过吗？'
    }
    await ElMessageBox.confirm(text, '审核通过', { type: 'warning' })
    const response = await approveReimbursement(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '审核失败')
    ElMessage.success('审核通过')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '审核失败')
  }
}

function openReject(row) {
  const blocked = approverBlockMessage(row)
  if (blocked) return ElMessage.warning(blocked)
  rejectRow.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function confirmReject() {
  if (!rejectReason.value.trim()) return ElMessage.warning('请填写驳回原因')
  actionLoading.value = true
  try {
    const response = await rejectReimbursement(rejectRow.value.id, { reason: rejectReason.value.trim() })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '驳回失败')
    ElMessage.success('报账单已驳回')
    rejectVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '驳回失败')
  } finally {
    actionLoading.value = false
  }
}

async function openReassign(row) {
  reassignRow.value = row
  reassignStaffId.value = null
  reassignStaffName.value = ''
  reassignRemark.value = ''
  reassignVisible.value = true
  if (reassignStaffs.value.length) return
  try {
    const response = await getApprovalFlowOptions()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载人员失败')
    reassignStaffs.value = response.data.data?.staffs || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载人员失败')
  }
}

function selectReassignStaff(staff) {
  if (!staff) return
  reassignStaffId.value = staff.id
  reassignStaffName.value = staff.staffName || ''
}

async function confirmReassign() {
  if (!reassignStaffId.value) return ElMessage.warning('请选择新审批人')
  actionLoading.value = true
  try {
    const response = await reassignReimbursement(reassignRow.value.id, {
      staffId: reassignStaffId.value,
      remark: reassignRemark.value.trim() || null
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '改派失败')
    ElMessage.success('审批人已改派')
    reassignVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '改派失败')
  } finally {
    actionLoading.value = false
  }
}

async function removeRow(row) {
  try {
    await ElMessageBox.confirm('确认删除该报账单吗？删除后附件一并逻辑删除。', '删除报账单', { type: 'warning' })
    const response = await deleteReimbursement(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('报账单已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}

function openReimburse(row) {
  reimburseRow.value = row
  Object.assign(paymentForm, { reimbursedAt: localDate(), payMethod: 1, accountId: null, remark: '' })
  reimburseVisible.value = true
  loadPaymentAccounts().then(() => {
    if (!paymentForm.accountId) paymentForm.accountId = defaultPaymentAccountId()
  })
}

// 默认选中启用的默认公共账户，减少手选和选错
function defaultPaymentAccountId() {
  const list = banks.value || []
  const hit = list.find(item => Number(item.isDefault) === 1) || list[0]
  return hit ? hit.id : null
}

// 付款账户下拉仅财务确认报销时按需加载，避免普通员工进入页面产生无权请求
let paymentAccountsLoading = null
async function loadPaymentAccounts() {
  if (banks.value.length) return
  if (paymentAccountsLoading) return paymentAccountsLoading
  paymentAccountsLoading = (async () => {
    try {
      const response = await getCompanyAccountOptions()
      if (response.data?.code === 0) banks.value = response.data?.data || []
    } catch (error) {
      // 无公共账户页面权限时保持为空，由后端校验兜底提示
    } finally {
      paymentAccountsLoading = null
    }
  })()
  return paymentAccountsLoading
}

async function confirmReimburse() {
  if (!paymentForm.accountId) {
    ElMessage.warning('请选择公共账户')
    return
  }
  actionLoading.value = true
  try {
    const response = await confirmReimbursement(reimburseRow.value.id, { ...paymentForm })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '生成流水失败')
    const flowNo = response.data?.data?.paymentFlowNo
    ElMessage.success(flowNo ? '已生成付款流水 ' + flowNo : '已生成付款流水')
    reimburseVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '生成流水失败')
  } finally {
    actionLoading.value = false
  }
}

function openFlowDetail(row) {
  // 走报账单专属付款流水接口，按报账可见性校验返回流水与账户名称快照，无需资金流水/公共账户页面权限
  flowTarget.value = { id: row.paymentFlowId, flowNo: row.paymentFlowNo, fetchUrl: `/fin/reimbursements/${row.id}/payment-flow` }
  flowDetailVisible.value = true
}

async function openRelationDialog() {
  relationDraft.value = form.relations.map(item => ({ ...item }))
  relationType.value = 1
  relationKeyword.value = ''
  relationDialogVisible.value = true
  await queryRelationOptions()
}

async function queryRelationOptions() {
  relationLoading.value = true
  try {
    const response = await getReimbursementRelationOptions({ relatedType: relationType.value, keyword: relationKeyword.value || undefined })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '关联单据查询失败')
    relationOptions.value = response.data.data || []
  } catch (error) {
    relationOptions.value = []
    ElMessage.error(error?.response?.data?.message || error.message || '关联单据查询失败')
  } finally {
    relationLoading.value = false
  }
}

function isRelationSelected(row) {
  const key = relationKey(row)
  return relationDraft.value.some(item => relationKey(item) === key)
}

function toggleRelation(row, checked) {
  const key = relationKey(row)
  if (checked) {
    if (!isRelationSelected(row)) relationDraft.value.push({ ...row, relatedType: relationType.value })
  } else {
    relationDraft.value = relationDraft.value.filter(item => relationKey(item) !== key)
  }
}

function confirmRelations() {
  form.relations = relationDraft.value.map(item => ({
    relatedType: item.relatedType ?? relationType.value,
    relatedId: item.id ?? item.relatedId,
    relatedNo: item.code ?? item.relatedNo,
    relatedName: item.name ?? item.relatedName
  }))
  relationDialogVisible.value = false
}

async function openAttachments(row) {
  attachmentRow.value = row
  attachmentFiles.value = []
  attachmentCategory.value = REIMBURSE_ATTACH_CATEGORIES[0]
  try {
    const response = await getReimbursementAttachments(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '附件加载失败')
    attachments.value = response.data.data || []
    attachmentDialogVisible.value = true
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '附件加载失败')
  }
}

function onAttachmentFilesChange(event) {
  attachmentFiles.value = Array.from(event.target.files || [])
}

async function uploadSelectedAttachments() {
  if (!attachmentCategory.value) return ElMessage.warning('请选择附件类型')
  if (!attachmentFiles.value.length) return ElMessage.warning('请选择附件文件')
  uploading.value = true
  try {
    const requests = []
    for (const file of attachmentFiles.value) {
      const response = await uploadAttachment(file)
      if (response.data?.code !== 0) throw new Error(response.data?.message || '附件上传失败')
      const data = response.data.data
      requests.push({ fileName: data.originalName, fileSize: data.size, mimeType: data.contentType, fileUrl: data.url, category: attachmentCategory.value })
    }
    const result = await saveReimbursementAttachments(attachmentRow.value.id, requests)
    if (result.data?.code !== 0) throw new Error(result.data?.message || '附件保存失败')
    attachments.value = result.data.data || []
    attachmentFiles.value = []
    if (attachmentInputRef.value) attachmentInputRef.value.value = ''
    ElMessage.success('附件上传成功')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '附件上传失败')
  } finally {
    uploading.value = false
  }
}

async function removeAttachment(row) {
  try {
    await ElMessageBox.confirm('确认删除该附件吗？', '删除附件', { type: 'warning' })
    const response = await deleteReimbursementAttachment(attachmentRow.value.id, row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除附件失败')
    const refreshed = await getReimbursementAttachments(attachmentRow.value.id)
    attachments.value = refreshed.data?.data || []
    ElMessage.success('附件已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除附件失败')
  }
}

async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    const response = await getReimbursementDetail(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '详情加载失败')
    detail.value = response.data.data
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

onMounted(async () => {
  await load()
})
</script>

<style scoped>
.reimbursement-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 2px 6px;
}

.relation-box {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.relation-box :deep(.el-input) {
  flex: 1;
}

.relation-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.attachment-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.attachment-type-label {
  color: var(--el-text-color-regular);
  font-size: 14px;
}

.relation-count {
  float: left;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.detail-section-title {
  margin: 18px 0 10px;
  color: var(--ct-navy);
  font-size: 14px;
}
.config-tip {
  margin-bottom: 14px;
}

.flow-node-preview {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 6px;
}

.flow-node-chip {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 20px;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  border: 1px solid var(--el-color-primary-light-7);
}

.flow-node-arrow {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
</style>
