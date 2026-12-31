<template>
  <section class="sample-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">生产管理 / 样衣管理</p>
        <h1 class="page-title">样衣管理</h1>
        <p class="page-desc">登记订单样衣、提交客户确认；客户确认通过后自动放行订单，允许创建生产计划。</p>
      </div>
      <el-button v-if="canAddSample" type="primary" @click="openCreate">新增样衣</el-button>
    </div>

    <section class="content-panel filter-panel">
      <el-input v-model="keyword" clearable placeholder="按样衣编号搜索" style="width:190px" @keyup.enter="search" @clear="search"/>
      <el-select v-model="orderFilter" clearable filterable placeholder="全部订单" style="width:210px" @change="search">
        <el-option v-for="item in filterOrderOptions" :key="item.id" :label="item.orderNo" :value="item.id"/>
      </el-select>
      <el-select v-model="statusFilter" clearable placeholder="样衣状态" style="width:150px" @change="search">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value"/>
      </el-select>
      <el-select v-model="confirmFilter" clearable placeholder="客户确认" style="width:140px" @change="search">
        <el-option v-for="item in confirmOptions" :key="item.value" :label="item.label" :value="item.value"/>
      </el-select>
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
    </section>

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe row-key="id" :empty-text="emptyText">
        <el-table-column prop="sampleNo" label="样衣编号" width="150"/>
        <el-table-column label="订单号" width="150">
          <template #default="{ row }">{{ row.orderNo || orderNo(row.orderId) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <StatusTag flow="SAMPLE" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户公司" min-width="160"/>
        <el-table-column prop="contactName" label="联系人" width="110"/>
        <el-table-column prop="contactPhone" label="联系电话" width="135"/>
        <el-table-column label="款式" min-width="170">
          <template #default="{ row }">{{ styleName(row.styleId) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="95">
          <template #default="{ row }">{{ optionText(sampleTypeOptions, row.sampleType) }}</template>
        </el-table-column>
        <el-table-column prop="roundNo" label="轮次" width="75"/>
        <el-table-column prop="qty" label="数量" width="75"/>
        <el-table-column label="打样人" width="120">
          <template #default="{ row }">{{ staffName(row.makerId) }}</template>
        </el-table-column>
        <el-table-column prop="sendDate" label="寄出日期" width="110"/>
        <el-table-column prop="expectBackDate" label="预计回复" width="110"/>
        <el-table-column label="确认结果" width="100">
          <template #default="{ row }">{{ optionText(confirmOptions, row.confirmResult) }}</template>
        </el-table-column>

        <el-table-column label="操作" fixed="right" width="430" align="center">
          <template #default="{ row }">
            <!-- 按钮显示条件集中在 config/flowRules.js 的 SAMPLE 规则，页面只给动作实现 -->
            <el-button
              v-for="action in rowActions(row)"
              :key="action.key"
              link
              :type="action.btn"
              :disabled="action.disabled"
              :title="action.key === 'remove' && action.disabled ? '已上传样衣文件，不能删除' : ''"
              @click="handlers[action.key]?.(row)"
            >{{ action.text }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
                     layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10,20,50,100]" :total="total"
                     @current-change="load" @size-change="search"/>
    </section>

    <!-- 查看样衣：已通过/已作废等不能编辑的样衣仍可查看完整信息 -->
    <el-dialog v-model="viewVisible" :title="'查看样衣' + (viewRow?.sampleNo ? ' - ' + viewRow.sampleNo : '')" width="800px" destroy-on-close>
      <el-descriptions v-if="viewRow" :column="2" border size="small">
        <el-descriptions-item label="样衣编号">{{ viewRow.sampleNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态"><StatusTag flow="SAMPLE" :value="viewRow.status" /></el-descriptions-item>
        <el-descriptions-item label="订单号">{{ viewRow.orderNo || orderNoMap[viewRow.orderId] || '—' }}</el-descriptions-item>
        <el-descriptions-item label="客户公司">{{ viewRow.customerName || unitName(viewRow.unitId) }}</el-descriptions-item>
        <el-descriptions-item label="款式">{{ styleName(viewRow.styleId) }}</el-descriptions-item>
        <el-descriptions-item label="样衣类型">{{ optionText(sampleTypeOptions, viewRow.sampleType) }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ viewRow.contactName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ viewRow.contactPhone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="打样轮次">{{ viewRow.roundNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="数量">{{ viewRow.qty || '—' }}</el-descriptions-item>
        <el-descriptions-item label="打样人">{{ staffName(viewRow.makerId) }}</el-descriptions-item>
        <el-descriptions-item label="打样费用">{{ viewRow.fee != null ? Number(viewRow.fee).toFixed(2) : '—' }}</el-descriptions-item>
        <el-descriptions-item label="寄出日期">{{ viewRow.sendDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="预计回复">{{ viewRow.expectBackDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="实际回收日期">{{ viewRow.backDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="快递单号">{{ viewRow.courierNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="客户确认结果">{{ optionText(confirmOptions, viewRow.confirmResult) }}</el-descriptions-item>
        <el-descriptions-item label="确认日期">{{ viewRow.confirmDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ viewRow.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
      <template #footer><el-button @click="viewVisible = false">关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="formVisible" :title="editingId ? '编辑样衣' : '新增样衣'" width="760px" destroy-on-close>
      <el-form :model="form" label-position="left" label-width="110px">
        <div class="sample-form-grid">
          <el-form-item label="样衣编号">
            <el-input v-model="form.sampleNo" disabled placeholder="由系统自动生成，无需填写"/>
          </el-form-item>
          <el-form-item label="订单" required>
            <el-select v-model="form.orderId" filterable clearable style="width:100%" @change="loadOrderStyles">
              <el-option v-for="item in orderOptions" :key="item.id"
                         :label="item.orderNo + ' · ' + unitName(item.unitId)" :value="item.id"/>
            </el-select>
          </el-form-item>
          <el-form-item label="款式" required>
            <el-select v-model="form.styleId" filterable style="width:100%">
              <el-option v-for="item in availableStyles" :key="item.id" :label="item.styleCode + ' ' + item.styleName"
                         :value="item.id"/>
            </el-select>
          </el-form-item>
          <el-form-item label="样衣类型">
            <el-select v-model="form.sampleType" style="width:100%">
              <el-option v-for="item in sampleTypeOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="打样轮次">
            <el-input v-model="form.roundNo" inputmode="numeric"/>
          </el-form-item>
          <el-form-item label="数量">
            <el-input v-model="form.qty" inputmode="numeric"/>
          </el-form-item>
          <el-form-item label="打样人">
            <el-select v-model="form.makerId" filterable clearable style="width:100%">
              <el-option v-for="item in staffOptions" :key="item.id"
                         :label="item.staffName + '（' + item.staffCode + '）'" :value="item.id"/>
            </el-select>
          </el-form-item>
          <el-form-item label="打样费用">
            <el-input v-model="form.fee" inputmode="decimal"/>
          </el-form-item>
          <el-form-item label="寄出日期">
            <el-date-picker v-model="form.sendDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="预计回复">
            <el-date-picker v-model="form.expectBackDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="快递单号">
            <el-input v-model="form.courierNo" maxlength="40"/>
          </el-form-item>
          <el-form-item label="备注" class="sample-wide">
            <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="200" show-word-limit/>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="formVisible=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="confirmVisible" title="客户样衣确认" width="520px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="确认结果">
          <el-radio-group v-model="confirmForm.confirmResult">
            <el-radio :value="1">通过</el-radio>
            <el-radio :value="2">不通过</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="确认日期">
          <el-date-picker v-model="confirmForm.confirmDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
        </el-form-item>
        <el-form-item label="客户意见">
          <el-input v-model="confirmForm.remark" type="textarea" :rows="3" maxlength="200" show-word-limit/>
        </el-form-item>
      </el-form>
      <el-alert v-if="confirmForm.confirmResult === 1" title="确认通过后，订单将自动放行，允许创建生产计划" type="success"
                show-icon :closable="false"/>
      <template #footer>
        <el-button @click="confirmVisible=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitConfirm">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="attachmentVisible" title="样衣附件" width="920px" top="6vh" destroy-on-close>
      <div v-if="attachmentSample && canEditAttachments" class="attachment-toolbar">
        <input ref="attachmentInputRef" type="file" multiple style="display:none" @change="onAttachmentFilesChange"/>
        <el-button type="primary" plain @click="attachmentInputRef?.click()">新增附件</el-button>
        <span v-if="attachmentFiles.length" class="selected-files">已选择 {{ attachmentFiles.length }} 个文件</span>
        <el-button type="primary" :loading="uploading" :disabled="!attachmentFiles.length" @click="uploadSelectedAttachments">上传选中文件</el-button>
      </div>
      <div v-else-if="attachmentSample" class="attachment-tip">当前样衣状态为{{ optionText(statusOptions, attachmentSample.status) }}，仅可查看附件。</div>
      <el-table :data="attachments" border stripe empty-text="暂无附件" height="60vh">
        <el-table-column prop="versionNo" label="版本" width="75"/>
        <el-table-column prop="fileName" label="文件名" min-width="220"/>
        <el-table-column label="大小" width="110">
          <template #default="{ row }">{{ fileSize(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="uploadTime" label="上传时间" width="170"/>
        <el-table-column label="操作" width="140">
          <template #default="{ row }"><a v-if="row.fileUrl" :href="row.fileUrl" target="_blank">查看</a><el-button v-if="canEditAttachments" link type="danger" @click="removeAttachment(row)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </section>
</template>

<script setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {ElMessage, ElMessageBox} from 'element-plus'
import {
  createSample,
  deleteSample,
  getEligibleSampleOrders,
  getSampleOrderDetail,
  getSampleAttachments,
  deleteSampleAttachment,
  getSamplePage,
  makeSample,
  saveSampleAttachments,
  confirmSample,
  updateSample
} from '../api/samples'
import {uploadAttachment} from '../api/system'
import {loadLookupData} from '../api/lookups'
import {SAMPLE_STATUS, PERMISSION_ACTION} from '../constants/business'
import {hasPermission} from '../utils/auth'
import {dictOptions, enumOptions} from '../utils/options'
import StatusTag from '../components/StatusTag.vue'
import {actionsOf} from '../config/flowRules'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const keyword = ref('')
const statusFilter = ref(null)
const orderFilter = ref(null)
const confirmFilter = ref(null)
const filterOrderOptions = ref([])
const formVisible = ref(false)
const viewVisible = ref(false)
const viewRow = ref(null)
const confirmVisible = ref(false)
const editingId = ref(null)
const activeSample = ref(null)
const form = reactive({})
const confirmForm = reactive({confirmResult: 1, confirmDate: '', remark: ''})
const uploadedAttachments = ref({})
const attachmentVisible = ref(false)
const attachmentSample = ref(null)
const attachmentFiles = ref([])
const attachments = ref([])
const uploading = ref(false)
const attachmentInputRef = ref(null)
// 待制作、待修正状态可维护附件，其他状态（含待确认）仅允许查看。
const canEditAttachments = computed(() => [SAMPLE_STATUS.MAKING, SAMPLE_STATUS.REJECTED].includes(attachmentSample.value?.status))
const orderOptions = ref([])
const orderItems = ref([])
const styleOptionsList = ref([])
const staffOptions = ref([])
const unitOptions = ref([])
const orderNoMap = ref({})
const statusOptions = computed(() => enumOptions('SAMPLE_STATUS'))

// 动作实现表：key 与 config/flowRules.js 中 SAMPLE 的 actions[].key 对应。
const handlers = { view: openView, edit: openEdit, attachments: openAttachments, made: makeMade, confirm: openConfirm, remove: remove }
// 样衣行操作按接口动作过滤：附件可查看，编辑/制作需修改权限，客户确认需审批权限，删除需删除权限。
const SAMPLE_ACTION_PERMISSIONS = {
  view: PERMISSION_ACTION.VIEW,
  edit: PERMISSION_ACTION.EDIT,
  attachments: PERMISSION_ACTION.VIEW,
  made: PERMISSION_ACTION.EDIT,
  confirm: PERMISSION_ACTION.APPROVE,
  remove: PERMISSION_ACTION.DELETE
}
const canAddSample = computed(() => hasPermission('/samples', PERMISSION_ACTION.ADD))
const rowActions = row => actionsOf('SAMPLE', row)
  .filter(action => !SAMPLE_ACTION_PERMISSIONS[action.key] || hasPermission('/samples', SAMPLE_ACTION_PERMISSIONS[action.key]))
const sampleTypeOptions = computed(() => dictOptions('SAMPLE_TYPE'))
const confirmOptions = computed(() => enumOptions('SAMPLE_CONFIRM_RESULT'))
const availableStyles = computed(() => orderItems.value.length ? styleOptionsList.value.filter(style => orderItems.value.some(item => Number(item.styleId) === Number(style.id))) : styleOptionsList.value)

const emptyText = computed(() => (String(keyword.value || '').trim() || statusFilter.value != null || orderFilter.value != null || confirmFilter.value != null)
  ? '没有符合条件的样衣，可调整筛选或点击「重置」'
  : '暂无样衣，点击右上角新增样衣')

// 分页加载样衣列表。
async function load() {
  loading.value = true
  try {
    const params = {current: current.value, size: size.value, keyword: keyword.value}
    if (statusFilter.value != null) params.status = statusFilter.value
    if (orderFilter.value != null) params.orderId = orderFilter.value
    if (confirmFilter.value != null) params.confirmResult = confirmFilter.value
    const response = await getSamplePage(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询失败')
    rows.value = response.data.data?.records || []
    total.value = response.data.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询样衣失败')
  } finally {
    loading.value = false
  }
}

// 回到第一页查询。
function search() {
  current.value = 1;
  load()
}

// 清空筛选条件。
function resetSearch() {
  keyword.value = '';
  statusFilter.value = null;
  orderFilter.value = null;
  confirmFilter.value = null;
  search()
}

// 加载基础下拉数据。
async function loadOptions() {
  const [styles, staffs, units, orders] = await Promise.all([loadLookupData('styles'), loadLookupData('staffs'), loadLookupData('units'), loadLookupData('orders')])
  styleOptionsList.value = styles;
  staffOptions.value = staffs;
  unitOptions.value = units;
  filterOrderOptions.value = orders
}

// 打开新增样衣弹框。
async function openCreate() {
  editingId.value = null;
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, {
    sampleNo: '',
    orderId: null,
    styleId: null,
    sampleType: 1,
    roundNo: 1,
    qty: 1,
    makerId: null,
    sendDate: '',
    expectBackDate: '',
    fee: 0,
    courierNo: '',
    remark: ''
  })
  orderItems.value = []
  await loadEligibleOrders()
  formVisible.value = true
}

// 查看样衣信息：已通过/已作废等不可编辑状态只读展示。
function openView(row) {
  viewRow.value = row
  viewVisible.value = true
}

// 打开编辑样衣弹框。
async function openEdit(row) {
  editingId.value = row.id;
  Object.keys(form).forEach(key => delete form[key]);
  Object.assign(form, row)
  await loadEligibleOrders()
  await loadOrderStyles(row.orderId)
  formVisible.value = true
}

// 加载可制作样衣的订单。
async function loadEligibleOrders() {
  const response = await getEligibleSampleOrders('')
  if (response.data?.code === 0) {
    orderOptions.value = response.data.data || []
    orderOptions.value.forEach(order => {
      orderNoMap.value[order.id] = order.orderNo
    })
  }
}

// 加载所选订单的明细款式。
async function loadOrderStyles(orderId) {
  if (!orderId) {
    orderItems.value = [];
    return
  }
  try {
    const response = await getSampleOrderDetail(orderId);
    orderItems.value = response.data?.data?.items || [];
    orderNoMap.value[orderId] = response.data?.data?.order?.orderNo
  } catch {
    orderItems.value = []
  }
}

// 保存样衣。
async function save() {
  if (!form.orderId || !form.styleId) return ElMessage.warning('请选择订单和款式')
  form.roundNo = Number(form.roundNo || 1);
  form.qty = Number(form.qty || 1);
  form.fee = Number(form.fee || 0)
  saving.value = true
  try {
    const response = editingId.value ? await updateSample(editingId.value, form) : await createSample(form)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存样衣失败')
    ElMessage.success('样衣保存成功');
    formVisible.value = false;
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存样衣失败')
  } finally {
    saving.value = false
  }
}

// 提交客户确认。
async function send(row) {
  try {
    await ElMessageBox.confirm('确认将该样衣提交客户确认吗？', '提交确认', {type: 'warning'});
    const r = await sendSample(row.id);
    if (r.data?.code !== 0) throw new Error(r.data?.message);
    ElMessage.success('已提交客户确认');
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '提交失败')
  }
}

// 打开客户确认弹框。
function openConfirm(row) {
  activeSample.value = row;
  confirmForm.confirmResult = 1;
  confirmForm.confirmDate = today();
  confirmForm.remark = '';
  confirmVisible.value = true
}

// 提交客户确认结果。
async function submitConfirm() {
  saving.value = true
  try {
    const response = await confirmSample(activeSample.value.id, confirmForm);
    if (response.data?.code !== 0) throw new Error(response.data?.message || '确认失败');
    ElMessage.success(confirmForm.confirmResult === 1 ? '样衣已通过，订单已放行' : '已记录客户不通过');
    confirmVisible.value = false;
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '确认失败')
  } finally {
    saving.value = false
  }
}

// 删除样衣：已上传样衣文件的样衣不允许删除。
async function remove(row) {
  if (Number(row.attachCount || 0) > 0) return ElMessage.warning('该样衣已上传样衣文件，不能删除');
  try {
    await ElMessageBox.confirm('确认删除该样衣吗？', '删除确认', {type: 'warning'});
    const r = await deleteSample(row.id);
    if (r.data?.code !== 0) throw new Error(r.data?.message);
    ElMessage.success('删除成功');
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}

// 返回订单号。
function orderNo(id) {
  return orderNoMap.value[id] || String(id || '—')
}

// 返回客户名称。
function unitName(id) {
  return unitOptions.value.find(item => Number(item.id) === Number(id))?.unitName || '—'
}

// 返回款式名称。
function styleName(id) {
  const item = styleOptionsList.value.find(x => Number(x.id) === Number(id));
  return item ? item.styleCode + ' ' + item.styleName : '—'
}

// 返回员工姓名。
function staffName(id) {
  return staffOptions.value.find(x => Number(x.id) === Number(id))?.staffName || '—'
}

// 返回枚举中文。
function optionText(options, value) {
  return options.find(x => x.value === value)?.label || '—'
}

// 打开样衣附件弹框并加载已有附件。
async function openAttachments(row) {
  attachmentSample.value = row;
  attachmentFiles.value = [];
  const response = await getSampleAttachments(row.id);
  attachments.value = response.data?.data || [];
  attachmentVisible.value = true
}

// 选择多个附件文件。
function onAttachmentFilesChange(event) {
  attachmentFiles.value = Array.from(event.target.files || [])
}

// 上传选中的多个附件并写入样衣附件记录。
async function uploadSelectedAttachments() {
  if (!attachmentFiles.value.length) return ElMessage.warning('请选择附件文件');
  uploading.value = true;
  try {
    const uploaded = [];
    for (const file of attachmentFiles.value) {
      const response = await uploadAttachment(file);
      if (response.data?.code !== 0) throw new Error(response.data?.message || '附件上传失败');
      const data = response.data.data;
      uploaded.push({fileName: data.originalName, fileUrl: data.url, fileSize: data.size, mimeType: data.contentType});
    }
    const result = await saveSampleAttachments(attachmentSample.value.id, uploaded);
    if (result.data?.code !== 0) throw new Error(result.data?.message || '附件保存失败');
    attachments.value = result.data.data || [];
    attachmentFiles.value = [];
    if (attachmentInputRef.value) attachmentInputRef.value.value = '';
    ElMessage.success('附件上传成功，版本号已递增')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '附件上传失败')
  } finally {
    uploading.value = false
  }
}

// 删除样衣附件并保留版本历史。
async function removeAttachment(row) {
  try {
    await ElMessageBox.confirm('确认删除该附件吗？', '删除附件', {type: 'warning'});
    const response = await deleteSampleAttachment(attachmentSample.value.id, row.id);
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除附件失败');
    const refreshed = await getSampleAttachments(attachmentSample.value.id);
    attachments.value = refreshed.data?.data || [];
    ElMessage.success('附件已删除')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除附件失败')
  }
}

// 上传附件后标记样衣已制作，状态变为待确认。
async function makeMade(row) {
  saving.value = true;
  try {
    const response = await makeSample(row.id, {remark: '样衣已制作并上传附件'});
    if (response.data?.code !== 0) throw new Error(response.data?.message || '操作失败');
    ElMessage.success('样衣已制作，状态已变为待确认');
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '操作失败')
  } finally {
    saving.value = false
  }
}

// 格式化附件大小。
function fileSize(value) {
  const bytes = Number(value || 0);
  return bytes < 1024 ? bytes + ' B' : bytes < 1024 * 1024 ? (bytes / 1024).toFixed(1) + ' KB' : (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

// 返回今天日期。
function today() {
  return new Date().toLocaleDateString('sv-SE')
}

onMounted(() => {
  loadOptions();
  load()
})
</script>

<style scoped>
.order-breadcrumb {
  margin: 0 0 7px;
  color: #2b6cb0;
  font-size: 12px
}

.attachment-tip {
  margin-bottom: 12px;
  padding: 9px 12px;
  color: #606266;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px
}

.attachment-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px
}

.selected-files {
  color: #606266;
  font-size: 13px
}

.filter-panel {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px
}

.table-panel {
  padding: 0
}

.pager {
  margin: 16px
}

.sample-form-grid {
  display: grid;
  grid-template-columns:repeat(2, minmax(0, 1fr));
  gap: 0 18px
}

.sample-wide {
  grid-column: 1/-1
}

@media (max-width: 800px) {
  .sample-form-grid {
    grid-template-columns:1fr
  }

  .sample-wide {
    grid-column: auto
  }
}
</style>
