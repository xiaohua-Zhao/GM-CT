<template>
  <section class="production-plan-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">生产管理 / 生产计划</p>
        <h1 class="page-title">生产计划</h1>
        <p class="page-desc">从评审通过且样衣已放行的订单中创建生产计划。一个计划只走一道工序，同一订单的裁剪、缝制、剪线、整烫、包装各建一张计划；先登记领料单，再下发生产生成出库单。</p>
      </div>
      <el-button type="primary" @click="openCreate">新增生产计划</el-button>
    </div>

    <section class="content-panel filter-panel">
      <el-input v-model="filters.keyword" clearable placeholder="生产计划单号" style="width:220px" @keyup.enter="search" />
      <el-select v-model="filters.stage" clearable placeholder="生产工序" style="width:150px">
        <el-option v-for="item in processStageOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </section>

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe row-key="id" :row-class-name="planRowClass">
        <el-table-column prop="prodPlanNo" label="生产计划单号" width="165" />
        <el-table-column label="订单号" width="150"><template #default="{ row }">{{ orderNoMap[row.orderId] || row.orderId || '—' }}</template></el-table-column>
        <el-table-column label="客户" min-width="160"><template #default="{ row }">{{ customerName(row.orderId) }}</template></el-table-column>
        <el-table-column label="归属部门" width="135"><template #default="{ row }">{{ deptName(row.deptId) }}</template></el-table-column>
        <el-table-column prop="prodQty" label="生产数量" width="100" />
        <el-table-column label="生产工序" width="105">
          <template #default="{ row }">
            <el-tag v-if="row.prodProcess" type="info">{{ optionText(processStageOptions, row.prodProcess) }}</el-tag>
            <span v-else style="color:#f56c6c">未指定</span>
          </template>
        </el-table-column>
        <el-table-column label="生产进度" width="150">
          <template #default="{ row }">
            <el-progress v-if="progressMap[row.id]" :percentage="Number(progressMap[row.id].rate || 0)"
                         :stroke-width="10"
                         :status="Number(progressMap[row.id].rate || 0) >= 100 ? 'success' : undefined" />
            <span v-else style="color: #94a3b8">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="startDate" label="计划开工" width="115" />
        <el-table-column prop="endDate" label="计划完工" width="115" />
        <el-table-column label="计划状态" width="110"><template #default="{ row }"><el-tag :type="planStatusType(row.status)">{{ optionText(planStatusOptions, row.status) }}</el-tag></template></el-table-column>
        <el-table-column label="驳回原因" min-width="180"><template #default="{ row }"><span v-if="row.rejectReason" style="color:#c0392b">{{ row.rejectReason }}</span><span v-else style="color:#94a3b8">—</span></template></el-table-column>
        <el-table-column label="计划人" width="125"><template #default="{ row }">{{ staffName(row.plannerId) }}</template></el-table-column>
        <el-table-column label="下达时间" width="165"><template #default="{ row }">{{ row.releaseTime || '—' }}</template></el-table-column>
        <el-table-column label="操作" fixed="right" width="290" align="center">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.status !== 1" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="openRequisition(row)">领料</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="releaseProduction(row)">下发生产</el-button>
            <el-button link type="danger" @click="removePlan(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10,20,50,100]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <!-- 新增 / 编辑生产计划 -->
    <el-dialog v-model="planVisible" :title="editingId ? '编辑生产计划' : '新增生产计划'" width="720px" destroy-on-close>
      <el-form :model="form" label-position="left" label-width="110px">
        <div class="plan-form-grid">
          <el-form-item label="生产计划号"><el-input v-model="form.prodPlanNo" disabled :placeholder="editingId ? '' : '保存后自动生成'" /></el-form-item>
          <el-form-item label="订单" required>
            <el-input :model-value="selectedOrderLabel" readonly placeholder="请从弹框选择订单">
              <template #append><el-button :disabled="!!editingId" @click="openOrderPicker">选择订单</el-button></template>
            </el-input>
          </el-form-item>
          <el-form-item label="生产工序" required>
            <el-select v-model="form.prodProcess" placeholder="该计划执行的工序" style="width:100%">
              <el-option v-for="item in processStageOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="归属部门"><el-select v-model="form.deptId" clearable filterable style="width:100%"><el-option v-for="item in deptOptions" :key="item.id" :label="item.deptName" :value="item.id" /></el-select></el-form-item>
          <el-form-item label="计划人"><el-input :model-value="plannerLabel" disabled :placeholder="form.deptId ? '该部门未设置负责人' : '选归属部门后自动带出'" /></el-form-item>
          <el-form-item label="生产数量" required><el-input v-model="form.prodQty" inputmode="numeric" @input="onIntegerInput('prodQty')" @blur="normalizeNumber('prodQty')" /></el-form-item>
          <el-form-item label="计划状态"><el-select v-model="form.status" disabled style="width:100%"><el-option v-for="item in planStatusOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
          <el-form-item label="计划开工" required><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="计划完工" required><el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="备注" class="plan-wide"><el-input v-model="form.remark" type="textarea" :rows="3" maxlength="200" show-word-limit /></el-form-item>
        </div>
      </el-form>

      <div class="plan-process-block">
        <div class="plan-process-head">
          <span>计划工序（报工只能选这些工序）</span>
          <div>
            <el-button size="small" @click="addProcessRow">添加工序</el-button>
            <el-button size="small" type="primary" :loading="processSaving" @click="saveProcesses">保存工序</el-button>
          </div>
        </div>
        <el-alert v-if="!editingId" type="info" :closable="false" show-icon
                  title="计划还没保存：点「保存工序」会先保存生产计划，再把工序清单一起写进数据库" style="margin-bottom:8px" />
        <el-table :data="processRows" size="small" border
                  empty-text="暂无工序：下发生产时会按款式工艺自动带出，也可手工添加">
          <el-table-column label="#" type="index" width="46" />
          <el-table-column label="工序名称" min-width="170">
            <template #default="{ row }"><el-input v-model="row.processName" maxlength="60" placeholder="如上领缝合" /></template>
          </el-table-column>
          <el-table-column label="计划件数" width="140">
            <template #default="{ row }"><el-input-number v-model="row.qtyPlan" :min="0" :precision="0" controls-position="right" style="width:100%" /></template>
          </el-table-column>
          <el-table-column label="单价（元/件）" width="150">
            <template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" controls-position="right" style="width:100%" /></template>
          </el-table-column>
          <el-table-column label="已报件数" width="100" align="right">
            <template #default="{ row }">{{ numText(row.qtyDone) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" @click="removeProcessRow($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="plan-process-tip">计划的大工序取自上面的「生产工序」；这里维护它下面的具体工序，例如缝制下的上领缝合、上袖缝合、侧缝合缝。</div>
      </div>
      <template #footer><el-button @click="planVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="savePlan">保存</el-button></template>
    </el-dialog>

    <!-- 选择可生产订单 -->
    <el-dialog v-model="orderPickerVisible" title="选择可生产订单" width="980px" destroy-on-close>
      <div class="picker-filters">
        <el-input v-model="orderFilters.keyword" clearable placeholder="订单号 / 客户名称" style="width:210px" @keyup.enter="searchEligibleOrders" />
        <el-select v-model="orderFilters.unitId" clearable filterable placeholder="客户单位" style="width:180px"><el-option v-for="item in unitOptions" :key="item.id" :label="item.unitName" :value="item.id" /></el-select>
        <el-date-picker v-model="orderFilters.orderDateStart" type="date" value-format="YYYY-MM-DD" placeholder="下单开始" style="width:140px" />
        <el-date-picker v-model="orderFilters.orderDateEnd" type="date" value-format="YYYY-MM-DD" placeholder="下单结束" style="width:140px" />
        <el-date-picker v-model="orderFilters.deliveryDateStart" type="date" value-format="YYYY-MM-DD" placeholder="交期开始" style="width:140px" />
        <el-date-picker v-model="orderFilters.deliveryDateEnd" type="date" value-format="YYYY-MM-DD" placeholder="交期结束" style="width:140px" />
        <el-button type="primary" plain @click="searchEligibleOrders">查询</el-button>
      </div>
      <el-table v-loading="orderLoading" :data="eligibleRows" border stripe highlight-current-row row-key="id" height="360px" @current-change="selectOrder">
        <el-table-column width="48"><template #default="{ row }"><el-radio :model-value="selectedOrder?.id" :value="row.id" @change="selectedOrder = row">&nbsp;</el-radio></template></el-table-column>
        <el-table-column prop="orderNo" label="订单号" width="155" />
        <el-table-column label="客户" min-width="170"><template #default="{ row }">{{ unitName(row.unitId) }}</template></el-table-column>
        <el-table-column prop="orderDate" label="下单日期" width="110" />
        <el-table-column prop="deliveryDatePlan" label="预计交期" width="110" />
        <el-table-column prop="qtyTotal" label="数量" width="90" />
        <el-table-column label="金额" width="115"><template #default="{ row }">{{ money(row.amountTotal) }}</template></el-table-column>
        <el-table-column label="状态" width="125"><template #default="{ row }">{{ optionText(orderStatusOptions, row.status) }}</template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="orderCurrent" v-model:page-size="orderSize" class="pager" background layout="total, prev, pager, next" :total="orderTotal" @current-change="loadEligibleOrders" />
      <template #footer><el-button @click="orderPickerVisible=false">取消</el-button><el-button type="primary" :disabled="!selectedOrder" @click="confirmOrder">确定选择</el-button></template>
    </el-dialog>

    <!-- 领料管理：一张领料单 = 同一单号下的多行明细，库里落在 t_pl_material_req 单表 -->
    <el-dialog v-model="reqVisible" title="领料管理" width="1150px" destroy-on-close @close="resetRequisition">
      <div v-loading="reqLoading">
        <div class="req-query">
          <el-input v-model="reqSearchNo" clearable placeholder="输入领料单号模糊查询，回车确认" style="width:400px"
                    @input="onReqSearchInput" @keyup.enter="applyReqSearch">
            <template #append><el-button @click="applyReqSearch">查询</el-button></template>
          </el-input>
          <span class="req-search-hint">{{ reqSearchHint }}</span>
        </div>
        <div class="req-toolbar">
          <el-button type="primary" plain :disabled="!planEditable" @click="newRequisition">新增领料单</el-button>
          <el-tag v-if="reqActive" :type="reqStatusTagType(reqActive.status)" style="margin-left:auto">{{ reqStatusText(reqActive.status) }}</el-tag>
          <el-tag v-else type="info" style="margin-left:auto">新建中</el-tag>
        </div>
        <el-alert v-if="!planEditable" type="info" :closable="false" show-icon style="margin-bottom:10px"
          title="该计划已下发生产：出库单已生成，请到「出入库流水」页面确认出库；确认后回到这里做组长确认领料。" />
        <div class="req-meta">
          <span>领料单号：<b>{{ isDraft ? (reqDraft.reqNo || '保存后自动生成') : (reqActive?.reqNo || '—') }}</b></span>
          <span v-if="!isDraft" style="margin-left:18px;color:#909399">申请日期：{{ reqActive?.reqDate || '—' }}　申请人：{{ staffName(reqActive?.applicantId) }}</span>
          <el-form inline>
            <el-form-item v-if="!isDraft" label="领料类型" style="margin:0 0 0 18px">
              <el-select v-model="reqDraft.reqType" disabled style="width:140px">
                <el-option v-for="t in reqTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
            <span v-else style="margin-left:18px;color:#909399">每行单独选主料/辅料；单据类型取首行</span>
          </el-form>
        </div>
        <el-table :data="isDraft ? reqDraft.items : (reqActive?.items || [])" border max-height="430px">
          <el-table-column label="#" width="50" type="index" />
          <el-table-column label="主料/辅料" width="125">
            <template #default="{ row }">
              <el-select v-if="isDraft" v-model="row.itemType" style="width:100%">
                <el-option v-for="t in reqTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
              <span v-else>{{ reqTypeText(row.itemType) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="物料" min-width="240">
            <template #default="{ row, $index }">
              <template v-if="isDraft">
                <el-input v-model="row.materialText" placeholder="输物料编码或名称，回车/失焦自动匹配"
                          @input="onMaterialTextInput(row)" @keyup.enter="matchMaterialByText(row)" @blur="matchMaterialByText(row)">
                  <template #append><el-button @click="openMaterialPicker($index)">选择</el-button></template>
                </el-input>
              </template>
              <span v-else>{{ [row.materialCode, row.materialName].filter(Boolean).join(' ') || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="部位" width="95">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.part" placeholder="整件" />
              <span v-else>{{ row.part || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="颜色" width="110">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.color" placeholder="如 藏青" />
              <span v-else>{{ row.color || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="unit" label="单位" width="70" />
          <el-table-column label="申请数量" width="110">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.qtyReq" @input="onDecimalInput(row,'qtyReq')" />
              <span v-else>{{ num(row.qtyReq) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="单价" width="100">
            <template #default="{ row }">
              <el-input v-if="isDraft" v-model="row.price" @input="onDecimalInput(row,'price')" />
              <span v-else>{{ num(row.price) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="110"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
          <el-table-column v-if="!isDraft" label="实发数量" width="100"><template #default="{ row }">{{ num(row.qtyIssued) }}</template></el-table-column>
          <el-table-column label="发料仓库" width="170">
            <template #default="{ row }">
              <el-select v-if="isDraft" v-model="row.warehouseId" filterable placeholder="必选" style="width:100%">
                <el-option v-for="w in warehouseOptions" :key="w.id" :label="[w.whCode, w.whName].filter(Boolean).join(' ')" :value="w.id" />
              </el-select>
              <span v-else>{{ warehouseName(row.warehouseId) }}</span>
            </template>
          </el-table-column>
          <el-table-column v-if="isDraft" label="操作" width="70" align="center">
            <template #default="{ $index }"><el-button link type="danger" @click="removeReqRow($index)">删除</el-button></template>
          </el-table-column>
        </el-table>
        <div v-if="reqActive?.stockOutNo" class="req-tip">
          对应出库单号：{{ reqActive.stockOutNo }}　状态：{{ reqStatusText(reqActive.status) }}　发料日期：{{ reqActive.issueDate || '—' }}
          <span v-if="reqActive.status === 2" style="color:#b45309">　（待出库：请到「出入库流水」页面点「确认出库」，库存不足会被整单拦下）</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="reqVisible=false">关闭</el-button>
        <template v-if="isDraft">
          <el-button type="primary" :loading="reqSaving" :disabled="!planEditable" @click="saveReqDraft">保存领料单</el-button>
        </template>
        <template v-else-if="reqActive">
          <el-button v-if="reqActive.status === 1 && planEditable" link type="primary" @click="editReqActive">编辑明细</el-button>
          <el-button v-if="reqActive.status === 1" type="danger" :disabled="!planEditable" @click="voidReq(reqActive)">作废</el-button>
          <el-button v-if="reqActive.status === 2" type="primary" @click="hintConfirmOut(reqActive)">去流水页确认出库</el-button>
          <el-button v-if="reqActive.status === 3" type="success" @click="confirmPickReq(reqActive)">组长确认领料</el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 选择物料：直接勾选物料页面里的数据 -->
    <el-dialog v-model="materialPickerVisible" title="选择物料" width="900px" append-to-body destroy-on-close>
      <el-input v-model="materialKeyword" clearable placeholder="按物料编码或名称搜索" style="width:300px;margin-bottom:10px" />
      <el-table :data="filteredMaterials" height="380" border highlight-current-row
                @current-change="onMaterialRowPick">
        <el-table-column width="50" align="center">
          <template #default="{ row }">
            <el-radio :model-value="materialPicked?.id" :value="row.id" @change="materialPicked = row">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column prop="matCode" label="物料编码" width="160" />
        <el-table-column prop="matName" label="物料名称" min-width="200" />
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column label="标准价" width="110" align="right">
          <template #default="{ row }">{{ numText(row.stdPrice) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="materialPickerVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!materialPicked" @click="confirmMaterialPick">确定</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPlanPage, getEligibleOrders, createPlan, updatePlan, deletePlan, releasePlan,
  getPlanProcesses, savePlanProcesses,
  getMaterialReqs, getMaterialReqTemplate, saveMaterialReq, confirmPickMaterialReq, voidMaterialReq,
  getPlanProgressBatch } from '../api/productionPlans'
import { getOrderFlow } from '../api/orderDetail'
import { loadLookupData } from '../api/lookups'

const loading = ref(false)
const saving = ref(false)
const processSaving = ref(false)
// 计划工序清单（t_pl_plan_process）：报工只能从这些工序里选。
const processRows = ref([])
const orderLoading = ref(false)
const rows = ref([])
const total = ref(0)
const progressMap = ref({})
const current = ref(1)
const size = ref(10)
const eligibleRows = ref([])
const orderTotal = ref(0)
const orderCurrent = ref(1)
const orderSize = ref(10)
const planVisible = ref(false)
const orderPickerVisible = ref(false)
const editingId = ref(null)
const selectedOrder = ref(null)
const orderInfo = ref(null)
const unitOptions = ref([])
const staffOptions = ref([])
const deptOptions = ref([])
const form = reactive({})
// 计划人固定取自「归属部门负责人」（t_ct_dept.leader_staff_id），不给手工选。
const plannerLabel = computed(() => {
  const id = form.plannerId
  if (!id) return ''
  const staff = staffOptions.value.find(x => Number(x.id) === Number(id))
  if (!staff) return '#' + id
  return staff.staffCode ? `${staff.staffName}（${staff.staffCode}）` : staff.staffName
})
const filters = reactive({ keyword: '', stage: null })
const orderFilters = reactive({ keyword: '', unitId: null, orderDateStart: '', orderDateEnd: '', deliveryDateStart: '', deliveryDateEnd: '' })
// 计划状态文案：1初始 2待生产 3生产中 4已完工 5暂停 6取消（码值不动）。
const planStatusOptions = [{ label: '初始', value: 1 }, { label: '待生产', value: 2 }, { label: '生产中', value: 3 }, { label: '已完工', value: 4 }, { label: '暂停', value: 5 }, { label: '取消', value: 6 }, { label: '已驳回', value: 7 }]
const processStageOptions = [{ label: '裁剪', value: 1 }, { label: '缝制', value: 2 }, { label: '剪线', value: 3 }, { label: '整烫', value: 4 }, { label: '包装', value: 5 }, { label: '质检', value: 6 }]
const orderStatusOptions = [{ label: '初始', value: 1 }, { label: '已审核', value: 2 }, { label: '生产中', value: 3 }, { label: '部分交付', value: 4 }, { label: '已完成', value: 5 }, { label: '延期', value: 6 }, { label: '暂停', value: 7 }, { label: '已关闭', value: 8 }, { label: '待复议', value: 9 }, { label: '样衣生成中', value: 10 }, { label: '待生产', value: 11 }]
const orderNoMap = ref({})
const orderMap = ref({})

// 领料弹窗状态：reqList 为按 req_no 聚合的单头列表，reqActive 为当前查看的单。
const reqVisible = ref(false)
const reqLoading = ref(false)
const reqSaving = ref(false)
const reqList = ref([])
const reqActive = ref(null)
const activeReqNo = ref(null)
const warehouseOptions = ref([])
const materialOptions = ref([])
const currentPlanRow = ref(null)
const reqDraft = reactive({ reqNo: null, reqType: 1, remark: '', items: [] })
// 领料单查询：手输单号模糊匹配，不做下拉选择。
const reqSearchNo = ref('')
const reqTypeOptions = [{ label: '主料', value: 1 }, { label: '辅料', value: 2 }, { label: '补料', value: 3 }]
const reqStatusOptions = [{ label: '新建', value: 1 }, { label: '待出库', value: 2 }, { label: '已出库', value: 3 }, { label: '已领料', value: 4 }, { label: '已作废', value: 5 }]
const isDraft = computed(() => reqActive.value === null)
// 仅初始状态的计划可新增/修改/作废领料单；已下发的只能查看与确认领料。
const planEditable = computed(() => currentPlanRow.value?.status === 1)
const materialMap = computed(() => { const m = {}; materialOptions.value.forEach(x => { m[x.id] = x }); return m })
// 物料弹框：从物料列表里勾选一行，写回当前编辑行。
const materialPickerVisible = ref(false)
const materialKeyword = ref('')
const materialPicked = ref(null)
const materialPickerIndex = ref(-1)
const filteredMaterials = computed(() => {
  const key = String(materialKeyword.value || '').trim().toLowerCase()
  if (!key) return materialOptions.value
  return materialOptions.value.filter(m => String(m.matCode || '').toLowerCase().includes(key)
    || String(m.matName || '').toLowerCase().includes(key))
})

async function load() {
  loading.value = true
  try {
    const response = await getPlanPage({ current: current.value, size: size.value, ...filters })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询失败')
    rows.value = response.data.data?.records || []
    total.value = response.data.data?.total || 0
    await loadOrderLabels(rows.value)
    await loadProgress(rows.value)
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '查询生产计划失败') }
  finally { loading.value = false }
}

// 批量拉取当前页计划的工序进度，进度按件数折算，报工后即刷新。
async function loadProgress(list) {
  const ids = list.map(row => row.id).filter(Boolean)
  if (!ids.length) {
    progressMap.value = {}
    return
  }
  try {
    const response = await getPlanProgressBatch(ids)
    if (response.data?.code !== 0) return
    const map = {}
    ;(response.data.data || []).forEach(item => { map[item.prodPlanId] = item })
    progressMap.value = map
  } catch {}
}
async function loadOrderLabels(list) {
  for (const row of list) {
    if (!row.orderId || orderNoMap.value[row.orderId]) continue
    try { const r = await getOrderFlow(row.orderId); const order = r.data?.data?.order; orderNoMap.value[row.orderId] = order?.orderNo || String(row.orderId); orderMap.value[row.orderId] = order } catch {}
  }
}
function search() { current.value = 1; load() }
function resetFilters() { filters.keyword = ''; filters.stage = null; search() }
async function loadOptions() {
  const [units, staffs, depts, warehouses, materials] = await Promise.all([
    loadLookupData('units'), loadLookupData('staffs'), loadLookupData('depts'),
    loadLookupData('warehouses'), loadLookupData('materials')
  ])
  unitOptions.value = units; staffOptions.value = staffs; deptOptions.value = depts
  warehouseOptions.value = warehouses; materialOptions.value = materials
}
// 计划人 = 归属部门负责人；部门没维护负责人时才保留原值。
function syncPlannerByDept(deptId) {
  if (!deptId) return false
  const dept = deptOptions.value.find(d => Number(d.id) === Number(deptId))
  const leader = dept && dept.leaderStaffId ? Number(dept.leaderStaffId) : null
  if (!leader) return false
  form.plannerId = leader
  return true
}
watch(() => form.deptId, (value) => {
  if (!value) return
  if (!syncPlannerByDept(value)) ElMessage.warning('该部门未设置负责人，请先在「部门管理」维护负责人')
})
function openCreate() { editingId.value = null; selectedOrder.value = null; orderInfo.value = null; processRows.value = []; resetForm(); planVisible.value = true }
async function openEdit(row) {
  editingId.value = row.id
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, row)
  syncPlannerByDept(row.deptId)
  selectedOrder.value = { id: row.orderId, orderNo: orderNoMap.value[row.orderId] || String(row.orderId) }
  try { const r = await getOrderFlow(row.orderId); orderInfo.value = r.data?.data?.order || null; selectedOrder.value = { ...selectedOrder.value, ...orderInfo.value } } catch {}
  await loadProcesses(row.id)
  planVisible.value = true
}

// ===== 计划工序清单 =====
async function loadProcesses(prodPlanId) {
  processRows.value = []
  if (!prodPlanId) return
  try {
    const r = await getPlanProcesses(prodPlanId)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '加载计划工序失败')
    processRows.value = (r.data?.data || []).map(row => ({
      processName: row.processName,
      qtyPlan: Number(row.qtyPlan || 0),
      price: Number(row.price || 0),
      qtyDone: Number(row.qtyDone || 0)
    }))
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '加载计划工序失败') }
}
function addProcessRow() {
  processRows.value.push({ processName: '', qtyPlan: Number(form.prodQty || 0), price: 0, qtyDone: 0 })
}
function removeProcessRow(index) {
  processRows.value.splice(index, 1)
}
// 计划必填校验：总保存与「保存工序」共用，避免落出残缺计划。
function validatePlanBeforeSave() {
  if (!form.orderId) { ElMessage.warning('请通过弹框选择订单'); return false }
  if (!form.prodProcess) { ElMessage.warning('请选择生产工序'); return false }
  if (!form.startDate || !form.endDate) { ElMessage.warning('请选择计划开工和完工日期'); return false }
  if (form.endDate < form.startDate) { ElMessage.warning('计划完工日不能早于开工日'); return false }
  normalizeNumber('prodQty')
  if (!form.prodQty || Number(form.prodQty) <= 0) { ElMessage.warning('生产数量必须大于 0'); return false }
  return true
}
// 新建计划并取回后端实体（含主键与自动生成的计划号）。
async function createPlanAndGetId() {
  const response = await createPlan(form)
  if (response.data?.code !== 0) throw new Error(response.data?.message || '保存生产计划失败')
  const created = response.data?.data
  if (!created?.id) throw new Error('计划已创建但未返回主键，请刷新后重试')
  return created
}
async function saveProcesses() {
  if (!form.prodProcess) return ElMessage.warning('请先选择生产工序')
  const rows = processRows.value
  if (!rows.length) return ElMessage.warning('请至少录入一条工序')
  if (rows.some(row => !String(row.processName || '').trim())) return ElMessage.warning('工序名称不能为空')
  if (rows.some(row => Number(row.qtyPlan || 0) <= 0)) return ElMessage.warning('工序计划件数必须大于 0')
  // 计划还没保存时，这里顺带把计划落库，保证「保存工序」单独点也能入库。
  const needCreate = !editingId.value
  if (needCreate && !validatePlanBeforeSave()) return
  processSaving.value = true
  try {
    if (needCreate) {
      const created = await createPlanAndGetId()
      editingId.value = created.id
      Object.assign(form, created)
      selectedOrder.value = { id: created.orderId, orderNo: orderNoMap.value[created.orderId] || String(created.orderId) }
    }
    const r = await savePlanProcesses(editingId.value, rows)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '保存工序失败')
    ElMessage.success(needCreate ? `计划 ${form.prodPlanNo || ''} 已保存，工序已入库` : '工序已保存')
    await loadProcesses(editingId.value)
    await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存工序失败') }
  finally { processSaving.value = false }
}
function resetForm() {
  Object.keys(form).forEach(key => delete form[key])
  Object.assign(form, { prodPlanNo: '', orderId: null, prodProcess: null, deptId: null, prodQty: 0, startDate: '', endDate: '', status: 1, plannerId: null, remark: '' })
}
function openOrderPicker() {
  orderFilters.keyword = ''; orderFilters.unitId = null; orderFilters.orderDateStart = ''; orderFilters.orderDateEnd = ''; orderFilters.deliveryDateStart = ''; orderFilters.deliveryDateEnd = ''
  orderCurrent.value = 1; selectedOrder.value = null; orderPickerVisible.value = true; loadEligibleOrders()
}
async function loadEligibleOrders() {
  orderLoading.value = true
  try {
    const response = await getEligibleOrders({ current: orderCurrent.value, size: orderSize.value, ...orderFilters })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可生产订单失败')
    eligibleRows.value = response.data.data?.records || []
    orderTotal.value = response.data.data?.total || 0
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '查询可生产订单失败') }
  finally { orderLoading.value = false }
}
function searchEligibleOrders() { orderCurrent.value = 1; loadEligibleOrders() }
function selectOrder(row) { if (row) selectedOrder.value = row }
function confirmOrder() {
  if (!selectedOrder.value) return ElMessage.warning('请选择订单')
  const order = selectedOrder.value
  form.orderId = order.id
  form.orderNo = order.orderNo
  form.deptId = order.deptId || form.deptId
  // 选订单后默认带出订单数量，允许改小但不可大于订单数量、不可小于等于 0。
  form.prodQty = order.qtyTotal != null ? Math.trunc(Number(order.qtyTotal)) : form.prodQty
  form.startDate = order.startDate || form.startDate
  form.endDate = order.deliveryDatePlan || form.endDate
  syncPlannerByDept(form.deptId)
  orderPickerVisible.value = false
}
function onIntegerInput(field) { form[field] = String(form[field] ?? '').replace(/\D/g, '') }
function normalizeNumber(field) { const value = Number(form[field]); form[field] = Number.isFinite(value) && value >= 0 ? Math.floor(value) : 0 }
async function savePlan() {
  if (!validatePlanBeforeSave()) return
  saving.value = true
  try {
    const response = editingId.value ? await updatePlan(editingId.value, form) : await createPlan(form)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存生产计划失败')
    ElMessage.success('生产计划保存成功'); planVisible.value = false; await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存生产计划失败') }
  finally { saving.value = false }
}
async function removePlan(row) {
  try { await ElMessageBox.confirm('确认取消该生产计划吗？', '删除确认', { type: 'warning' }); const r = await deletePlan(row.id); if (r.data?.code !== 0) throw new Error(r.data?.message); ElMessage.success('取消成功'); await load() }
  catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败') }
}
async function releaseProduction(row) {
  try {
    await ElMessageBox.confirm(`将按领料单生成出库单（此时不校验库存、不扣库存），并只生成「${optionText(processStageOptions, row.prodProcess)}」工序的任务，确认继续？`, '下发生产确认', { type: 'warning' })
  } catch { return }
  saving.value = true
  try {
    const r = await releasePlan(row.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '下发生产失败')
    ElMessage.success('下发成功，已生成出库记录与工序任务'); await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '下发生产失败') }
  finally { saving.value = false }
}

// ===== 领料弹窗（单表 t_pl_material_req，按 req_no 聚合成一张单） =====
function openRequisition(row) { currentPlanRow.value = row; reqVisible.value = true; loadRequisitions() }
async function loadRequisitions() {
  reqLoading.value = true
  try {
    const r = await getMaterialReqs(currentPlanRow.value.id)
    reqList.value = r.data?.data || []
    if (reqList.value.length) { selectReq(reqList.value[0]) } else { startDraft() }
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '加载领料单失败') }
  finally { reqLoading.value = false }
}
function selectReq(req) { reqActive.value = JSON.parse(JSON.stringify(req)); activeReqNo.value = req.reqNo }
// 领料单查询：按输入的单号做模糊匹配，唯一命中即切换，多个只提示候选，不放下拉列表。
function matchedReqs() {
  const key = String(reqSearchNo.value || '').trim().toLowerCase()
  if (!key) return reqList.value
  return reqList.value.filter(r => String(r.reqNo || '').toLowerCase().includes(key))
}
const reqSearchHint = computed(() => {
  if (!reqList.value.length) return '该计划暂无领料单，点「新增领料单」开始录入'
  const key = String(reqSearchNo.value || '').trim()
  if (!key) return `共 ${reqList.value.length} 张领料单`
  const hits = matchedReqs()
  if (!hits.length) return '没有匹配的领料单'
  const names = hits.slice(0, 4).map(r => r.reqNo).join('、')
  return `匹配 ${hits.length} 张：${names}${hits.length > 4 ? ' 等' : ''}`
})
function onReqSearchInput() { /* 输入过程只刷新提示，不自动切换当前单据 */ }
function applyReqSearch() {
  const hits = matchedReqs()
  if (!hits.length) { ElMessage.warning('没有匹配的领料单'); return }
  if (hits.length > 1) {
    ElMessage.info(`匹配 ${hits.length} 张，请输入更完整的单号：` + hits.slice(0, 3).map(r => r.reqNo).join('、'))
    return
  }
  selectReq(hits[0]); reqSearchNo.value = hits[0].reqNo
}
function startDraft() {
  if (!planEditable.value) return
  reqActive.value = null; activeReqNo.value = null
  reqDraft.reqNo = null; reqDraft.reqType = 1; reqDraft.remark = ''; reqDraft.items = []
  // 直接落一行空白明细：主料/辅料、物料、数量、仓库都在行里填，最后统一点保存。
  addReqRow()
}
// 新增领料单：已展示的明细一律保留，新行插到列表第一行。
function newRequisition() {
  if (!planEditable.value) { ElMessage.warning('计划已下发生产，不能再新增领料单'); return }
  if (reqActive.value) adoptActiveAsDraft()
  // 整张草稿都还是空行时不再叠加，避免连点堆出一排空白行。
  if (reqDraft.items.length && reqDraft.items.every(isBlankReqRow)) {
    ElMessage.info('列表第一行已经是空白行，直接填写即可')
    return
  }
  reqDraft.items.unshift(buildBlankReqRow(reqDraft.items[0]))
}
// 判断某行是否还是未录入的空白行。
function isBlankReqRow(row) {
  return !row.materialId && !Number(row.qtyReq || 0) && !String(row.color || '').trim()
}
// 把当前查看的单据整体拉进草稿：单据号沿用原值，保存时按行复用原主键与原行号。
function adoptActiveAsDraft() {
  if (!reqActive.value) return
  reqDraft.reqNo = reqActive.value.reqNo
  reqDraft.reqType = reqActive.value.reqType
  reqDraft.remark = reqActive.value.remark || ''
  reqDraft.items = (reqActive.value.items || []).map(buildDraftRowFromSaved)
  reqActive.value = null; activeReqNo.value = null
}
function editReqActive() { adoptActiveAsDraft() }
// 已保存行转草稿行：物料编码/名称优先用库里的快照，缺失时按物料主数据补齐。
function buildDraftRowFromSaved(it) {
  const material = it.materialId ? materialMap.value[it.materialId] : null
  const code = it.materialCode || material?.matCode || ''
  const name = it.materialName || material?.matName || ''
  return {
    materialId: it.materialId, materialCode: code, materialName: name,
    materialText: [code, name].filter(Boolean).join(' '),
    itemType: it.itemType || it.reqType || 1,
    part: it.part || '整件', color: it.color || '', unit: it.unit || '',
    qtyReq: Number(it.qtyReq || 0), price: Number(it.price || 0),
    warehouseId: it.warehouseId, remark: it.remark || ''
  }
}
// 空白行：类型/单位/仓库沿用参考行，减少重复录入。
function buildBlankReqRow(base) {
  return {
    materialId: null, materialCode: '', materialName: '', materialText: '',
    itemType: base?.itemType || reqDraft.reqType || 1,
    part: '整件', color: '', unit: base?.unit || '米', qtyReq: 0, price: 0,
    warehouseId: base?.warehouseId || null, remark: ''
  }
}
function addReqRow() {
  const last = reqDraft.items[reqDraft.items.length - 1]
  reqDraft.items.push(buildBlankReqRow(last))
}
function removeReqRow(index) { reqDraft.items.splice(index, 1) }
function openMaterialPicker(index) {
  materialPickerIndex.value = index
  materialKeyword.value = ''
  const row = reqDraft.items[index]
  materialPicked.value = row && row.materialId ? (materialMap.value[row.materialId] || null) : null
  materialPickerVisible.value = true
}
function onMaterialRowPick(row) { if (row) materialPicked.value = row }
// 把物料主数据写回行：同步编码/名称/显示文本，单位与单价缺省时才带出。
function applyMaterialToRow(row, material) {
  if (!row || !material) return
  row.materialId = material.id
  row.materialCode = material.matCode || ''
  row.materialName = material.matName || ''
  row.materialText = [row.materialCode, row.materialName].filter(Boolean).join(' ')
  if (!row.unit) row.unit = material.unit || '米'
  if ((!row.price || Number(row.price) === 0) && material.stdPrice) row.price = Number(material.stdPrice)
}
function confirmMaterialPick() {
  const row = reqDraft.items[materialPickerIndex.value]
  if (!row || !materialPicked.value) return
  applyMaterialToRow(row, materialPicked.value)
  materialPickerVisible.value = false
}
// 手输物料：先按编码精确匹配，再按"编码 名称"模糊匹配；唯一命中即回填，多个只提示候选。
function matchMaterialByText(row) {
  const text = String(row.materialText || '').trim()
  if (!text) { row.materialId = null; row.materialCode = ''; row.materialName = ''; return }
  const lower = text.toLowerCase()
  const byCode = materialOptions.value.find(m => String(m.matCode || '').toLowerCase() === lower)
  if (byCode) { applyMaterialToRow(row, byCode); return }
  const hits = materialOptions.value.filter(m => `${m.matCode || ''} ${m.matName || ''}`.toLowerCase().includes(lower))
  if (!hits.length) {
    row.materialId = null
    ElMessage.warning(`未找到匹配「${text}」的物料，可点右侧「选择」从清单里挑`)
    return
  }
  if (hits.length === 1) { applyMaterialToRow(row, hits[0]); return }
  row.materialId = null
  const names = hits.slice(0, 3).map(m => [m.matCode, m.matName].filter(Boolean).join(' ')).join('、')
  ElMessage.warning(`匹配到 ${hits.length} 条，请输入更完整的编码或名称：${names}${hits.length > 3 ? ' 等' : ''}`)
}
// 改动物料文本即作废已选物料，避免文本与落库物料不一致。
function onMaterialTextInput(row) { row.materialId = null; row.materialCode = ''; row.materialName = '' }
function onDecimalInput(row, field) { const v = Number(String(row[field] ?? '').replace(/[^\d.]/g, '')); row[field] = Number.isFinite(v) ? v : 0 }
async function saveReqDraft() {
  if (!reqDraft.items.length) return ElMessage.warning('请至少添加一条领料明细')
  for (let i = 0; i < reqDraft.items.length; i++) {
    const it = reqDraft.items[i]
    if (!it.itemType) return ElMessage.warning(`第 ${i + 1} 行请选择主料或辅料`)
    if (!it.materialId) return ElMessage.warning(`第 ${i + 1} 行未选择物料`)
    if (!it.qtyReq || Number(it.qtyReq) <= 0) return ElMessage.warning(`第 ${i + 1} 行申请数量必须大于 0`)
    if (!it.warehouseId) return ElMessage.warning(`第 ${i + 1} 行未选择发料仓库`)
  }
  reqSaving.value = true
  try {
    const payload = {
      reqNo: reqDraft.reqNo,
      // 单据级类型取首行，行级类型才是真正落库的口径。
      reqType: Number(reqDraft.items[0]?.itemType || reqDraft.reqType || 1),
      remark: reqDraft.remark,
      items: reqDraft.items.map(it => ({
        materialId: it.materialId, itemType: it.itemType, part: it.part, color: it.color, unit: it.unit,
        qtyReq: Number(it.qtyReq || 0), price: Number(it.price || 0),
        warehouseId: it.warehouseId, remark: it.remark
      }))
    }
    const r = await saveMaterialReq(currentPlanRow.value.id, payload)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '保存领料单失败')
    ElMessage.success('领料单已保存'); await loadRequisitions()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '保存领料单失败') }
  finally { reqSaving.value = false }
}
// 待出库：提示到出入库流水页确认出库。
function hintConfirmOut(req) {
  ElMessage.info(`出库单 ${req.stockOutNo} 已生成，请到「出入库流水」页面找到该单号并点「确认出库」；库存不足会被整单拦下。`)
}
// 组长确认领料：已出库 → 已领料。
async function confirmPickReq(req) {
  try {
    await ElMessageBox.confirm(`确认领料单 ${req.reqNo} 的材料已到车间吗？`, '组长确认领料', { type: 'warning' })
    const r = await confirmPickMaterialReq(currentPlanRow.value.id, req.reqNo)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '确认领料失败')
    ElMessage.success('已确认领料'); await loadRequisitions()
  } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '确认领料失败') }
}
async function voidReq(req) {
  try {
    await ElMessageBox.confirm(`确认作废领料单 ${req.reqNo} 吗？`, '作废确认', { type: 'warning' })
    const r = await voidMaterialReq(currentPlanRow.value.id, req.reqNo)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '作废失败')
    ElMessage.success('已作废'); await loadRequisitions()
  } catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '作废失败') }
}
function resetRequisition() { reqList.value = []; reqActive.value = null; activeReqNo.value = null; reqSearchNo.value = ''; reqDraft.reqNo = null; reqDraft.items = [] }

// 展示辅助。
function unitName(id) { return unitOptions.value.find(item => Number(item.id) === Number(id))?.unitName || '—' }
function deptName(id) { return deptOptions.value.find(item => Number(item.id) === Number(id))?.deptName || '—' }
function staffName(id) { const item = staffOptions.value.find(x => Number(x.id) === Number(id)); return item ? item.staffName : '—' }
function customerName(orderId) { const order = orderMap.value[orderId]; return order ? unitName(order.unitId) : '—' }
function warehouseName(id) { const w = warehouseOptions.value.find(x => Number(x.id) === Number(id)); return w ? [w.whCode, w.whName].filter(Boolean).join(' ') : '—' }
function optionText(options, value) { return options.find(x => x.value === value)?.label || '—' }
function reqTypeText(v) { return optionText(reqTypeOptions, v) }
function reqStatusText(v) { return optionText(reqStatusOptions, v) }
function reqStatusTagType(v) { return ({ 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'danger' })[v] || 'info' }
function numText(value) { const n = Number(value || 0); return Number.isFinite(n) ? (Number.isInteger(n) ? n : n.toFixed(2)) : 0 }
function money(value) { return '¥' + Number(value || 0).toFixed(2) }
function num(value) { const n = Number(value || 0); return Number.isFinite(n) ? n : 0 }
function planStatusType(status) { return ({ 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'warning', 6: 'danger', 7: 'danger' })[status] || 'info' }
// 已驳回（7）的计划整行标红，便于生产计划页直接定位问题单。
function planRowClass({ row }) { return Number(row?.status) === 7 ? 'row-rejected' : '' }
const selectedOrderLabel = ref('')
function updateSelectedOrderLabel() { selectedOrderLabel.value = selectedOrder.value ? ((selectedOrder.value.orderNo || '') + (selectedOrder.value.unitId ? ' · ' + unitName(selectedOrder.value.unitId) : '')) : '' }
watch(selectedOrder, updateSelectedOrderLabel, { immediate: true })

onMounted(() => { loadOptions(); load() })
</script>

<style scoped>
.order-breadcrumb{margin:0 0 7px;color:#2b6cb0;font-size:12px}.filter-panel,.picker-filters{display:flex;flex-wrap:wrap;gap:10px}.filter-panel{margin-bottom:14px}.picker-filters{margin-bottom:14px}.table-panel{padding:0}.pager{margin:16px}.plan-form-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}.plan-wide{grid-column:1/-1}@media(max-width:800px){.plan-form-grid{grid-template-columns:1fr}.plan-wide{grid-column:auto}}
.req-toolbar{display:flex;align-items:center;gap:10px;margin-bottom:12px;flex-wrap:wrap}
.req-query{display:flex;align-items:center;gap:10px;margin-bottom:10px;flex-wrap:wrap}
.req-search-hint{font-size:12px;color:#909399}.req-meta{display:flex;align-items:center;margin-bottom:10px}.req-tip{margin-top:8px;color:#909399;font-size:12px}
.plan-process-block{margin-top:6px;border-top:1px dashed #dcdfe6;padding-top:12px}
.plan-process-head{display:flex;align-items:center;justify-content:space-between;margin-bottom:8px;font-size:13px;font-weight:600;color:#303133}
.plan-process-tip{margin-top:8px;color:#909399;font-size:12px;line-height:1.6}
</style>
