<template>
  <section class="workspace-page">
    <div class="page-heading">
      <div>
        <h1 class="page-title">外部加工</h1>
        <p class="page-desc">外部加工包含委外加工与受托加工：委外加工管理外发成品、送出材料与回货；受托加工管理客户来料、加工工序单价与成品交付，并联动仓库与财务流水。</p>
      </div>
      <div class="page-actions">
        <el-button @click="loadList">刷新</el-button>
        <el-button v-if="canAdd" type="primary" @click="openCreate">新增{{ activeTab === 'out' ? '委外加工' : '受托加工' }}</el-button>
      </div>
    </div>

    <div class="workspace-tabs">
      <button type="button" class="workspace-tab" :class="{ active: activeTab === 'out' }" @click="switchTab('out')">委外加工 <span class="tab-count">({{ counts.out }})</span></button>
      <button type="button" class="workspace-tab" :class="{ active: activeTab === 'in' }" @click="switchTab('in')">受托加工 <span class="tab-count">({{ counts.in }})</span></button>
    </div>

    <div class="flow-strip">{{ flowText }}</div>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="filter-row">
          <el-input v-model="keyword" clearable :placeholder="activeTab === 'out' ? '搜索委外单号 / 加工厂 / 款式' : '搜索受托单号 / 委托单位 / 款式'" style="width:250px" @keyup.enter="loadList" @clear="loadList" />
          <el-input v-if="activeTab === 'out'" v-model="orderNoFilter" clearable placeholder="来源订单号" style="width:170px" @keyup.enter="loadList" @clear="loadList" />
          <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width:150px" @change="loadList">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-button type="primary" plain @click="loadList">查询</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
        <span class="picker-tip">共 {{ rows.length }} 条</span>
      </div>

      <el-table v-if="activeTab === 'out'" v-loading="loading" :data="rows" border :empty-text="emptyText" @row-click="goDetail">
        <el-table-column label="委外单号" width="150">
          <template #default="{ row }"><el-button link type="primary" @click.stop="goDetail(row)">{{ row.outNo }}</el-button></template>
        </el-table-column>
        <el-table-column prop="supplierName" label="加工厂" min-width="140" show-overflow-tooltip />
        <el-table-column prop="orderNo" label="来源订单" width="130" />
        <el-table-column prop="styleName" label="款式" min-width="130" show-overflow-tooltip />
        <el-table-column prop="qtyOut" label="发出数量" width="90" />
        <el-table-column label="回货数量" width="115">
          <template #default="{ row }">
            <div>{{ row.qtyBack ?? 0 }}</div>
            <div class="progress-bar"><i :style="{ width: progressPct(row.qtyBack, row.qtyOut) }"></i></div>
          </template>
        </el-table-column>
        <el-table-column label="加工单价" width="100"><template #default="{ row }">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="加工金额" width="110"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="sendDate" label="发出日期" width="105" />
        <el-table-column prop="expectBackDate" label="预计回货" width="105" />
        <el-table-column label="状态" width="95">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openReceive(row)">回货登记</el-button>
            <el-button link @click.stop="goDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-table v-else v-loading="loading" :data="rows" border :empty-text="emptyText" @row-click="goDetail">
        <el-table-column label="受托单号" width="150">
          <template #default="{ row }"><el-button link type="primary" @click.stop="goDetail(row)">{{ row.inNo }}</el-button></template>
        </el-table-column>
        <el-table-column prop="unitName" label="委托方" min-width="140" show-overflow-tooltip />
        <el-table-column prop="clientNo" label="客户单号" width="120" />
        <el-table-column label="款式 / 加工范围" min-width="160">
          <template #default="{ row }">
            <div>{{ row.styleName || '—' }}</div>
            <div class="sub-text">{{ row.processSummary || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="来料数量" width="90"><template #default="{ row }">{{ row.materialQty ?? 0 }}</template></el-table-column>
        <el-table-column prop="qtyIn" label="应交付" width="85" />
        <el-table-column label="已交付" width="105">
          <template #default="{ row }">
            <div>{{ row.qtyDelivered ?? 0 }}</div>
            <div class="progress-bar"><i :style="{ width: progressPct(row.qtyDelivered, row.qtyIn) }"></i></div>
          </template>
        </el-table-column>
        <el-table-column label="加工单价" width="95"><template #default="{ row }">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="加工费金额" width="105"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="receiveDate" label="来料日期" width="105" />
        <el-table-column prop="deliverDatePlan" label="交期" width="105" />
        <el-table-column label="状态" width="95">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="openDeliver(row)">交付登记</el-button>
            <el-button link @click.stop="goDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <!-- 新增委外加工 -->
    <el-dialog v-model="outDialog" title="新增委外加工" width="1120px" destroy-on-close>
      <el-form label-position="top">
        <div class="grid3">
          <el-form-item label="外协加工厂" required>
            <div class="picker-field">
              <el-input :model-value="supplierDisplay" readonly placeholder="点击选择供应商" @click="openLookup('supplier')" />
              <el-button @click="openLookup('supplier')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="加工厂名称">
            <el-input :model-value="outForm.supplierName" disabled placeholder="选择供应商后回填" />
          </el-form-item>
          <el-form-item label="来源订单号">
            <div class="picker-field">
              <el-input :model-value="orderDisplay" readonly placeholder="点击选择订单" @click="openLookup('order')" />
              <el-button @click="openLookup('order')">选择</el-button>
              <el-button v-if="outForm.orderId" text @click="clearOrder">清除</el-button>
            </div>
          </el-form-item>
          <el-form-item label="联系人">
            <el-input :model-value="outForm.supplierContact" disabled placeholder="选择供应商后回填" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input :model-value="outForm.supplierPhone" disabled placeholder="选择供应商后回填" />
          </el-form-item>
          <el-form-item label="供应商地址">
            <el-input :model-value="outForm.supplierAddress" disabled placeholder="选择供应商后回填" />
          </el-form-item>
          <el-form-item label="发出日期"><el-date-picker v-model="outForm.sendDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="预计回货日"><el-date-picker v-model="outForm.expectBackDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="备注"><el-input v-model="outForm.remark" placeholder="特殊工艺、交期等说明" /></el-form-item>
        </div>
      </el-form>

      <div class="section-heading">
        <strong>外发加工成品/半成品</strong>
        <el-button size="small" type="primary" plain @click="outForm.items.push(newOutItem())">新增一行</el-button>
      </div>
      <el-table :data="outForm.items" border size="small">
        <el-table-column label="款式" min-width="175">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="styleDisplay(row)" readonly placeholder="点击选择款式" @click="openLookup('style', row)" />
              <el-button @click="openLookup('style', row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="成品名称" min-width="120"><template #default="{ row }"><el-input v-model="row.itemName" placeholder="名称" /></template></el-table-column>
        <el-table-column label="颜色" width="80"><template #default="{ row }"><el-input v-model="row.color" /></template></el-table-column>
        <el-table-column label="尺码" width="70"><template #default="{ row }"><el-input v-model="row.size" /></template></el-table-column>
        <el-table-column label="加工范围（行级）" min-width="175">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="row.processScope" readonly placeholder="选择工序（可多选）" @click="openProcessDialog(row)" />
              <el-button @click="openProcessDialog(row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="数量" width="95"><template #default="{ row }"><el-input-number v-model="row.qty" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="加工单价" width="95"><template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" :disabled="outForm.items.length === 1" @click="outForm.items.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>

      <div class="section-heading" style="margin-top:16px">
        <strong>送出材料明细</strong>
        <el-button size="small" type="primary" plain @click="outForm.materials.push(newOutMaterial())">新增材料</el-button>
      </div>
      <el-table :data="outForm.materials" border size="small" empty-text="可先保存单据，后续补录送料明细">
        <el-table-column label="物料" min-width="185">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="materialDisplay(row)" readonly placeholder="点击选择物料" @click="openLookup('material', row)" />
              <el-button @click="openLookup('material', row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="编码" width="105"><template #default="{ row }"><el-input v-model="row.materialCode" /></template></el-table-column>
        <el-table-column label="名称" min-width="115"><template #default="{ row }"><el-input v-model="row.materialName" /></template></el-table-column>
        <el-table-column label="规格/颜色" min-width="125"><template #default="{ row }"><el-input v-model="row.spec" /></template></el-table-column>
        <el-table-column label="单位" width="70"><template #default="{ row }"><el-input v-model="row.unit" /></template></el-table-column>
        <el-table-column label="送出数量" width="100"><template #default="{ row }"><el-input-number v-model="row.qtyOut" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="损耗率(%)" width="95"><template #default="{ row }"><el-input-number v-model="row.lossRate" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" @click="outForm.materials.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="outDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitOut">保存并进入详情</el-button>
      </template>
    </el-dialog>

    <!-- 新增受托加工 -->
    <el-dialog v-model="inDialog" title="新增受托加工" width="1160px" destroy-on-close>
      <el-form label-position="top">
        <div class="grid3">
          <el-form-item label="委托单位" required>
            <div class="picker-field">
              <el-input :model-value="unitDisplay" readonly placeholder="点击选择客户单位" @click="openLookup('unit')" />
              <el-button @click="openLookup('unit')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="委托单位名称">
            <el-input :model-value="inForm.unitName" disabled placeholder="选择委托单位后回填" />
          </el-form-item>
          <el-form-item label="客户委托单号"><el-input v-model="inForm.clientNo" placeholder="选填" /></el-form-item>
          <el-form-item label="联系人">
            <el-input :model-value="inForm.unitContact" disabled placeholder="选择委托单位后回填" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input :model-value="inForm.unitPhone" disabled placeholder="选择委托单位后回填" />
          </el-form-item>
          <el-form-item label="客户地址">
            <el-input :model-value="inForm.unitAddress" disabled placeholder="选择委托单位后回填" />
          </el-form-item>
          <el-form-item label="款式">
            <div class="picker-field">
              <el-input :model-value="inStyleDisplay" readonly placeholder="点击选择款式" @click="openLookup('inStyle')" />
              <el-button @click="openLookup('inStyle')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="来料方式">
            <el-select v-model="inForm.materialSource" style="width:100%">
              <el-option label="客供料" :value="1" /><el-option label="我方采购" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="接单日期"><el-date-picker v-model="inForm.receiveDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="约定交付日"><el-date-picker v-model="inForm.deliverDatePlan" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="inForm.remark" /></el-form-item>
        </div>
      </el-form>

      <div class="section-heading">
        <strong>加工成品明细</strong>
        <el-button size="small" type="primary" plain @click="inForm.items.push(newInItem())">新增一行</el-button>
      </div>
      <el-table :data="inForm.items" border size="small">
        <el-table-column label="款式" min-width="170">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="styleDisplay(row)" readonly placeholder="点击选择款式" @click="openLookup('inItemStyle', row)" />
              <el-button @click="openLookup('inItemStyle', row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="成品名称" min-width="115"><template #default="{ row }"><el-input v-model="row.itemName" /></template></el-table-column>
        <el-table-column label="颜色" width="75"><template #default="{ row }"><el-input v-model="row.color" /></template></el-table-column>
        <el-table-column label="尺码" width="65"><template #default="{ row }"><el-input v-model="row.size" /></template></el-table-column>
        <el-table-column label="加工范围（行级）" min-width="170">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="row.processScope" readonly placeholder="选择工序（可多选）" @click="openProcessDialog(row)" />
              <el-button @click="openProcessDialog(row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="数量" width="95"><template #default="{ row }"><el-input-number v-model="row.qty" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" :disabled="inForm.items.length === 1" @click="inForm.items.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>

      <div class="section-heading" style="margin-top:16px">
        <strong>客户来料明细</strong>
        <el-button size="small" type="primary" plain @click="inForm.materials.push(newInMaterial())">新增来料</el-button>
      </div>
      <el-table :data="inForm.materials" border size="small" empty-text="可先保存单据，后续登记来料">
        <el-table-column label="来料" min-width="180">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="materialDisplay(row)" readonly placeholder="点击选择物料" @click="openLookup('inMaterial', row)" />
              <el-button @click="openLookup('inMaterial', row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="来料编码" width="100"><template #default="{ row }"><el-input v-model="row.materialCode" /></template></el-table-column>
        <el-table-column label="名称" min-width="105"><template #default="{ row }"><el-input v-model="row.materialName" /></template></el-table-column>
        <el-table-column label="规格/颜色" min-width="115"><template #default="{ row }"><el-input v-model="row.spec" /></template></el-table-column>
        <el-table-column label="单位" width="65"><template #default="{ row }"><el-input v-model="row.unit" /></template></el-table-column>
        <el-table-column label="收到数量" width="95"><template #default="{ row }"><el-input-number v-model="row.qtyReceived" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="定额耗用" width="95"><template #default="{ row }"><el-input-number v-model="row.quotaUse" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="损耗率(%)" width="90"><template #default="{ row }"><el-input-number v-model="row.lossRate" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" @click="inForm.materials.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>

      <div class="section-heading" style="margin-top:16px">
        <strong>加工工序及单价</strong>
        <el-button size="small" type="primary" plain @click="inForm.processes.push(newInProcess())">新增工序</el-button>
      </div>
      <el-table :data="inForm.processes" border size="small">
        <el-table-column label="工序" min-width="190">
          <template #default="{ row }">
            <div class="picker-field cell-picker">
              <el-input :model-value="row.processName" readonly placeholder="点击选择款式工序" @click="openInProcessLookup(row)" />
              <el-button @click="openInProcessLookup(row)">选择</el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="加工数量" width="110"><template #default="{ row }"><el-input-number v-model="row.qty" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="工序单价" width="110"><template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="金额" width="105"><template #default="{ row }">{{ money(Number(row.qty || 0) * Number(row.price || 0)) }}</template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" :disabled="inForm.processes.length === 1" @click="inForm.processes.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>
      <div class="arrive-summary">工序金额合计 <b>{{ money(processTotal) }}</b></div>
      <template #footer>
        <el-button @click="inDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitIn">保存并进入详情</el-button>
      </template>
    </el-dialog>

    <!-- 回货 / 交付登记 -->
    <el-dialog v-model="receiveDialog" :title="activeTab === 'out' ? '委外回货登记' : '受托成品交付登记'" width="480px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="单据"><el-input :model-value="receiveTargetNo" disabled /></el-form-item>
        <el-form-item label="本次数量" required><el-input-number v-model="receiveForm.qty" :min="0.01" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="业务日期"><el-date-picker v-model="receiveForm.date" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="receiveForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="receiveDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReceive">确认登记</el-button>
      </template>
    </el-dialog>

    <!-- 款式工序多选 -->
    <el-dialog v-model="processDialog" :title="processTitle" width="560px" destroy-on-close>
      <el-input v-model="processKeyword" clearable placeholder="搜索工序名称" />
      <el-empty v-if="!loadingStyleProcesses && !filteredStyleProcesses.length" description="该款式暂未维护工序" :image-size="64" />
      <el-checkbox-group v-else v-loading="loadingStyleProcesses" v-model="processChecked" class="process-check-grid">
        <el-checkbox v-for="p in filteredStyleProcesses" :key="p.id" :value="p.processName">
          {{ p.processName }}<span class="process-stage">{{ stageLabel(p.processStage) }}</span>
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="processDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmProcessScope">确定选择</el-button>
      </template>
    </el-dialog>

    <LookupPickerDialog v-model="lookupDialog" :title="lookupConfig.title" :rows="lookupConfig.rows"
                        :columns="lookupConfig.columns" :filters="lookupConfig.filters"
                        :selected-key="lookupConfig.selectedKey" @confirm="confirmLookup" />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loadLookupData } from '../api/lookups'
import {
  createInOrder, createOutOrder, deliverInOrder, listInOrders, listOutOrders, listStyleProcesses, receiveOutOrder
} from '../api/outsourcing'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import { PERMISSION_ACTION } from '../constants/business'
import { hasPermission } from '../utils/auth'

const router = useRouter()
// 外部加工页面新增单据对应 POST /api/oc/**，按「外部加工-新增」控制按钮。
const canAdd = computed(() => hasPermission('/outsourcing', PERMISSION_ACTION.ADD))
const activeTab = ref('out')
const keyword = ref('')
const orderNoFilter = ref('')
const statusFilter = ref(null)
const emptyText = computed(() => {
  const filtered = String(keyword.value || '').trim() !== '' || (activeTab.value === 'out' && String(orderNoFilter.value || '').trim() !== '') || statusFilter.value != null
  const base = activeTab.value === 'out' ? '委外加工单' : '受托加工单'
  return filtered ? `没有符合条件的${base}，可调整筛选或清空条件` : `暂无${base}，点击右上角新增`
})
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const counts = reactive({ out: 0, in: 0 })
const flowText = computed(() => activeTab.value === 'out'
  ? '委外加工流程：新增委外单 → 发料出库 → 外部加工 → 回货登记/入库 → 回货对账 → 加工费结算付款'
  : '受托加工流程：客户来料收货 → 来料质检/入库 → 领料生产 → 成品交付 → 加工费对账开票收款')

const suppliers = ref([])
const styles = ref([])
const materials = ref([])
const units = ref([])
const processes = ref([])
const orders = ref([])

const lookupDialog = ref(false)
const lookupType = ref('')
const pickerTarget = ref(null)
const processDialog = ref(false)
const processTarget = ref(null)
const processKeyword = ref('')
const processChecked = ref([])
const styleProcesses = ref([])
const loadingStyleProcesses = ref(false)
const inPickerProcesses = ref([])
const styleProcessCache = new Map()

const outDialog = ref(false)
const inDialog = ref(false)
const receiveDialog = ref(false)
const receiveTarget = ref(null)
const receiveTargetNo = ref('')
const receiveForm = reactive({ qty: 0, date: today(), remark: '' })

const OUT_STATUS = { 1: '待发出', 2: '已发出', 3: '加工中', 4: '已回货', 5: '结算完成', 6: '取消' }
const IN_STATUS = { 1: '待接单', 2: '已接单', 3: '生产中', 4: '已交付', 5: '结算完成', 6: '取消' }

const statusOptions = computed(() => Object.entries(activeTab.value === 'out' ? OUT_STATUS : IN_STATUS)
  .map(([value, label]) => ({ value: Number(value), label })))
const processTotal = computed(() => (inForm.processes || []).reduce((sum, p) => sum + Number(p.qty || 0) * Number(p.price || 0), 0))

const STAGE_LABELS = { 1: '裁剪', 2: '缝制', 3: '剪线', 4: '整烫', 5: '包装', 6: '质检' }
const stageLabel = stage => STAGE_LABELS[Number(stage)] || ''

const supplierDisplay = computed(() => {
  const row = suppliers.value.find(item => Number(item.id) === Number(outForm.supplierId))
  return row ? [row.supCode, row.supName].filter(Boolean).join(' · ') : outForm.supplierName || ''
})
const orderDisplay = computed(() => {
  const row = orders.value.find(item => Number(item.id) === Number(outForm.orderId))
  return row ? [row.orderNo, row.orderName].filter(Boolean).join(' · ') : outForm.orderNo || ''
})
const unitDisplay = computed(() => {
  const row = units.value.find(item => Number(item.id) === Number(inForm.unitId))
  return row ? [row.unitCode, row.unitName].filter(Boolean).join(' · ') : inForm.unitName || ''
})
const inStyleDisplay = computed(() => {
  const row = styles.value.find(item => Number(item.id) === Number(inForm.styleId))
  return row ? [row.styleCode, row.styleName].filter(Boolean).join(' ') : [inForm.styleCode, inForm.styleName].filter(Boolean).join(' ')
})
const filteredStyleProcesses = computed(() => {
  const kw = processKeyword.value.trim().toLowerCase()
  if (!kw) return styleProcesses.value
  return styleProcesses.value.filter(p => String(p.processName || '').toLowerCase().includes(kw))
})
const processTitle = computed(() => {
  const row = processTarget.value
  return '选择加工范围' + (row && styleDisplay(row) ? ' · ' + styleDisplay(row) : '')
})
const lookupConfig = computed(() => {
  const common = (title, rows, columns, filters, selectedKey) => ({ title, rows, columns, filters, selectedKey })
  if (lookupType.value === 'supplier') {
    return common('选择外协加工厂（供应商）', suppliers.value, [
      { prop: 'supCode', label: '供应商编码', width: 130 },
      { prop: 'supName', label: '供应商名称', minWidth: 170 },
      { prop: 'contact', label: '联系人', width: 100 },
      { prop: 'phone', label: '联系电话', width: 135 },
      { prop: 'address', label: '供应商地址', minWidth: 190 }
    ], [{ prop: 'supName', label: '供应商名称' }, { prop: 'supCode', label: '供应商编码' }], outForm.supplierId)
  }
  if (lookupType.value === 'order') {
    return common('选择来源订单', orders.value, [
      { prop: 'orderNo', label: '订单号', width: 145 },
      { prop: 'orderName', label: '订单名称', minWidth: 160 },
      { prop: 'unitName', label: '客户名称', minWidth: 150 },
      { prop: 'orderDate', label: '下单日期', width: 110 }
    ], [{ prop: 'orderNo', label: '订单号' }, { prop: 'orderName', label: '订单名称' }, { prop: 'unitName', label: '客户名称' }], outForm.orderId)
  }
  if (lookupType.value === 'style') {
    return common('选择款式', styles.value, [
      { prop: 'styleCode', label: '款号', width: 120 },
      { prop: 'styleName', label: '款式名称', minWidth: 170 },
      { prop: 'category', label: '品类', width: 100 },
      { prop: 'season', label: '季节', width: 90 }
    ], [{ prop: 'styleName', label: '款式名称' }, { prop: 'styleCode', label: '款号' }], pickerTarget.value?.styleId)
  }
  if (lookupType.value === 'material') {
    return common('选择物料', materials.value, [
      { prop: 'matCode', label: '物料编码', width: 130 },
      { prop: 'matName', label: '物料名称', minWidth: 160 },
      { prop: 'spec', label: '规格', width: 120 },
      { prop: 'color', label: '颜色', width: 90 },
      { prop: 'unit', label: '单位', width: 70 }
    ], [{ prop: 'matName', label: '物料名称' }, { prop: 'matCode', label: '物料编码' }, { prop: 'spec', label: '规格' }], pickerTarget.value?.materialId)
  }
  if (lookupType.value === 'unit') {
    return common('选择委托单位', units.value, [
      { prop: 'unitCode', label: '单位编码', width: 120 },
      { prop: 'unitName', label: '单位名称', minWidth: 170 },
      { prop: 'contact', label: '联系人', width: 100 },
      { prop: 'phone', label: '联系电话', width: 135 },
      { prop: 'deliveryAddr', label: '地址', minWidth: 190 }
    ], [{ prop: 'unitName', label: '单位名称' }, { prop: 'unitCode', label: '单位编码' }], inForm.unitId)
  }
  if (lookupType.value === 'inStyle' || lookupType.value === 'inItemStyle') {
    const selectedKey = lookupType.value === 'inStyle' ? inForm.styleId : pickerTarget.value?.styleId
    return common('选择款式', styles.value, [
      { prop: 'styleCode', label: '款号', width: 120 },
      { prop: 'styleName', label: '款式名称', minWidth: 170 },
      { prop: 'category', label: '品类', width: 100 },
      { prop: 'season', label: '季节', width: 90 }
    ], [{ prop: 'styleName', label: '款式名称' }, { prop: 'styleCode', label: '款号' }], selectedKey)
  }
  if (lookupType.value === 'inMaterial') {
    return common('选择来料物料', materials.value, [
      { prop: 'matCode', label: '物料编码', width: 130 },
      { prop: 'matName', label: '物料名称', minWidth: 160 },
      { prop: 'spec', label: '规格', width: 120 },
      { prop: 'color', label: '颜色', width: 90 },
      { prop: 'unit', label: '单位', width: 70 }
    ], [{ prop: 'matName', label: '物料名称' }, { prop: 'matCode', label: '物料编码' }, { prop: 'spec', label: '规格' }], pickerTarget.value?.materialId)
  }
  if (lookupType.value === 'inProcess') {
    return common('选择款式工序', inPickerProcesses.value, [
      { prop: 'seqNo', label: '序号', width: 70 },
      { prop: 'processName', label: '工序名称', minWidth: 180 },
      { prop: 'processStage', label: '阶段', width: 90, render: row => stageLabel(row.processStage) || '—' },
      { prop: 'piecePrice', label: '计件单价', width: 110, render: row => Number(row.piecePrice || 0).toFixed(4) }
    ], [{ prop: 'processName', label: '工序名称' }], inPickerProcesses.value.find(p => p.processName === pickerTarget.value?.processName)?.id)
  }
  return common('选择数据', [], [], [], null)
})

const outForm = reactive({
  supplierId: null, supplierName: '', supplierContact: '', supplierPhone: '', supplierAddress: '',
  orderId: null, orderNo: '', sendDate: today(), expectBackDate: '', remark: '', items: [newOutItem()], materials: []
})
const inForm = reactive({
  unitId: null, unitName: '', unitContact: '', unitPhone: '', unitAddress: '',
  clientNo: '', styleId: null, styleName: '', styleCode: '', materialSource: 1,
  receiveDate: today(), deliverDatePlan: '', remark: '', items: [newInItem()], materials: [], processes: [newInProcess()]
})

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
function newOutItem() { return { styleId: null, itemName: '', styleCode: '', color: '', size: '', processScope: '', qty: 1, price: 0 } }
function newOutMaterial() { return { materialId: null, materialCode: '', materialName: '', spec: '', unit: '', qtyOut: 0, lossRate: 0, remark: '' } }
function newInItem() { return { styleId: null, itemName: '', styleCode: '', color: '', size: '', processScope: '', qty: 1, price: 0 } }
function newInMaterial() { return { materialId: null, materialCode: '', materialName: '', spec: '', unit: '', qtyReceived: 0, quotaUse: 0, lossRate: 0, remark: '' } }
function newInProcess() { return { processName: '', qty: 1, price: 0, remark: '' } }

function money(value) { return Number(value || 0).toFixed(2) }
function progressPct(done, total) {
  const t = Number(total || 0)
  if (t <= 0) return '0%'
  return Math.min(100, Math.max(0, Math.round(Number(done || 0) / t * 100))) + '%'
}
function statusLabel(status) { return (activeTab.value === 'out' ? OUT_STATUS : IN_STATUS)[status] || status || '—' }
function statusTag(status) {
  const map = { 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'success', 6: 'info' }
  return map[Number(status)] || 'info'
}

function switchTab(tab) {
  activeTab.value = tab
  keyword.value = ''
  orderNoFilter.value = ''
  statusFilter.value = null
  loadList()
}

function resetSearch() {
  keyword.value = ''
  orderNoFilter.value = ''
  statusFilter.value = null
  loadList()
}

async function loadCounts() {
  try {
    const [outRes, inRes] = await Promise.all([listOutOrders({}), listInOrders({})])
    counts.out = outRes.data?.code === 0 ? (outRes.data.data || []).length : counts.out
    counts.in = inRes.data?.code === 0 ? (inRes.data.data || []).length : counts.in
  } catch { /* 数量加载失败不影响列表 */ }
}

async function loadList() {
  loading.value = true
  try {
    const params = {
    keyword: keyword.value || undefined,
    status: statusFilter.value ?? undefined,
    orderNo: activeTab.value === 'out' ? (orderNoFilter.value.trim() || undefined) : undefined
  }
    const response = activeTab.value === 'out' ? await listOutOrders(params) : await listInOrders(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载失败')
    rows.value = response.data.data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function goDetail(row) {
  if (activeTab.value === 'out') router.push('/outsourcing/out/' + row.id)
  else router.push('/outsourcing/in/' + row.id)
}

function openCreate() {
  if (activeTab.value === 'out') {
    Object.assign(outForm, {
      supplierId: null, supplierName: '', supplierContact: '', supplierPhone: '', supplierAddress: '',
      orderId: null, orderNo: '', sendDate: today(), expectBackDate: '', remark: '', items: [newOutItem()], materials: []
    })
    outDialog.value = true
  } else {
    Object.assign(inForm, {
      unitId: null, unitName: '', unitContact: '', unitPhone: '', unitAddress: '',
      clientNo: '', styleId: null, styleName: '', styleCode: '', materialSource: 1,
      receiveDate: today(), deliverDatePlan: '', remark: '', items: [newInItem()], materials: [], processes: [newInProcess()]
    })
    inDialog.value = true
  }
}

function styleDisplay(row) {
  const style = styles.value.find(s => Number(s.id) === Number(row.styleId))
  return style ? [style.styleCode, style.styleName].filter(Boolean).join(' ') : [row.styleCode, row.itemName].filter(Boolean).join(' ')
}
function materialDisplay(row) {
  return [row.materialCode, row.materialName].filter(Boolean).join(' ')
}
function openLookup(type, target = null) {
  lookupType.value = type
  pickerTarget.value = target
  lookupDialog.value = true
}
function clearOrder() {
  outForm.orderId = null
  outForm.orderNo = ''
}
function confirmLookup(picked) {
  if (!picked) return
  if (lookupType.value === 'supplier') {
    Object.assign(outForm, {
      supplierId: picked.id,
      supplierName: picked.supName || '',
      supplierContact: picked.contact || '',
      supplierPhone: picked.phone || '',
      supplierAddress: picked.address || ''
    })
  } else if (lookupType.value === 'order') {
    outForm.orderId = picked.id
    outForm.orderNo = picked.orderNo || ''
  } else if (lookupType.value === 'style' && pickerTarget.value) {
    pickerTarget.value.styleId = picked.id
    pickerTarget.value.styleCode = picked.styleCode || ''
    pickerTarget.value.itemName = picked.styleName || ''
    pickerTarget.value.processScope = ''
  } else if (lookupType.value === 'material' && pickerTarget.value) {
    pickerTarget.value.materialId = picked.id
    pickerTarget.value.materialCode = picked.matCode || ''
    pickerTarget.value.materialName = picked.matName || ''
    pickerTarget.value.spec = [picked.spec, picked.color].filter(Boolean).join(' / ')
    pickerTarget.value.unit = picked.unit || ''
  } else if (lookupType.value === 'unit') {
    Object.assign(inForm, {
      unitId: picked.id,
      unitName: picked.unitName || '',
      unitContact: picked.contact || '',
      unitPhone: picked.phone || '',
      unitAddress: picked.deliveryAddr || ''
    })
  } else if (lookupType.value === 'inStyle') {
    inForm.styleId = picked.id
    inForm.styleName = picked.styleName || ''
    inForm.styleCode = picked.styleCode || ''
    const first = inForm.items[0]
    if (first && !first.styleId && !first.itemName) {
      first.styleId = picked.id
      first.styleCode = picked.styleCode || ''
      first.itemName = picked.styleName || ''
      first.processScope = ''
    }
  } else if (lookupType.value === 'inItemStyle' && pickerTarget.value) {
    pickerTarget.value.styleId = picked.id
    pickerTarget.value.styleCode = picked.styleCode || ''
    pickerTarget.value.itemName = picked.styleName || ''
    pickerTarget.value.processScope = ''
  } else if (lookupType.value === 'inMaterial' && pickerTarget.value) {
    pickerTarget.value.materialId = picked.id
    pickerTarget.value.materialCode = picked.matCode || ''
    pickerTarget.value.materialName = picked.matName || ''
    pickerTarget.value.spec = [picked.spec, picked.color].filter(Boolean).join(' / ')
    pickerTarget.value.unit = picked.unit || ''
  } else if (lookupType.value === 'inProcess' && pickerTarget.value) {
    pickerTarget.value.processName = picked.processName || ''
    if (picked.piecePrice != null) pickerTarget.value.price = Number(picked.piecePrice)
  }
}
async function loadStyleProcesses(styleId) {
  const key = String(styleId)
  if (styleProcessCache.has(key)) return styleProcessCache.get(key)
  const response = await listStyleProcesses(styleId)
  if (response.data?.code !== 0) throw new Error(response.data?.message || '查询款式工序失败')
  const rows = response.data.data || []
  styleProcessCache.set(key, rows)
  return rows
}
async function openProcessDialog(row) {
  if (!row.styleId) return ElMessage.warning('请先选择款式')
  processTarget.value = row
  processKeyword.value = ''
  styleProcesses.value = []
  loadingStyleProcesses.value = true
  processDialog.value = true
  try {
    styleProcesses.value = await loadStyleProcesses(row.styleId)
    const names = styleProcesses.value.map(p => p.processName).filter(Boolean)
    const existing = String(row.processScope || '').split(/[、,，;；]/).map(v => v.trim()).filter(Boolean)
    processChecked.value = existing.filter(name => names.includes(name))
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '查询款式工序失败')
  } finally {
    loadingStyleProcesses.value = false
  }
}
async function openInProcessLookup(row) {
  const styleId = inForm.styleId || (inForm.items || []).find(it => it.styleId)?.styleId
  if (!styleId) return ElMessage.warning('请先选择款式')
  try {
    const rows = await loadStyleProcesses(styleId)
    if (!rows.length) return ElMessage.warning('该款式暂未维护工序')
    inPickerProcesses.value = rows
    lookupType.value = 'inProcess'
    pickerTarget.value = row
    lookupDialog.value = true
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '查询款式工序失败')
  }
}
function confirmProcessScope() {
  if (!processTarget.value) return
  processTarget.value.processScope = processChecked.value.join('、')
  processDialog.value = false
}
function onInStyleChange(id) {
  const style = styles.value.find(s => s.id === id)
  inForm.styleName = style ? style.styleName : ''
  if (inForm.items[0] && !inForm.items[0].styleId && !inForm.items[0].itemName) {
    inForm.items[0].styleId = id
    onInItemStyle(inForm.items[0], id)
  }
}
function onInItemStyle(row, id) {
  const style = styles.value.find(s => s.id === id)
  if (style) { row.itemName = style.styleName; row.styleCode = style.styleCode }
}
function onMaterialPick(row, id) {
  const material = materials.value.find(m => m.id === id)
  if (!material) return
  row.materialCode = material.matCode
  row.materialName = material.matName
  row.spec = [material.spec, material.color].filter(Boolean).join(' / ')
  row.unit = material.unit
}
function onProcessPick(row, name) {
  const process = processes.value.find(p => p.processName === name)
  if (process && process.basePrice != null) row.price = Number(process.basePrice)
}

async function submitOut() {
  if (!outForm.supplierId) return ElMessage.warning('请选择外协加工厂')
  if (!outForm.items.length || outForm.items.some(item => Number(item.qty) <= 0)) return ElMessage.warning('请填写外发数量')
  if (outForm.items.some(item => !item.itemName && !item.styleId)) return ElMessage.warning('外发明细请填写成品名称或选择款式')
  saving.value = true
  try {
    const payload = {
      supplierId: outForm.supplierId,
      orderId: outForm.orderId || null,
      orderNo: outForm.orderNo || '',
      sendDate: outForm.sendDate,
      expectBackDate: outForm.expectBackDate,
      remark: outForm.remark,
      items: outForm.items.map(item => ({
        styleId: item.styleId || null,
        itemName: item.itemName,
        color: item.color,
        size: item.size,
        processScope: item.processScope,
        qty: item.qty,
        price: item.price,
        remark: ''
      })),
      materials: outForm.materials.map(m => ({
        materialId: m.materialId || null,
        materialCode: m.materialCode,
        materialName: m.materialName,
        spec: m.spec,
        unit: m.unit,
        qtyOut: m.qtyOut,
        lossRate: m.lossRate,
        remark: m.remark || ''
      }))
    }
    const response = await createOutOrder(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('委外单创建成功')
    outDialog.value = false
    router.push('/outsourcing/out/' + response.data.data.id)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '保存失败')
  } finally { saving.value = false }
}

async function submitIn() {
  if (!inForm.unitId) return ElMessage.warning('请选择委托单位')
  if (!inForm.items.length || inForm.items.some(item => Number(item.qty) <= 0)) return ElMessage.warning('请填写加工成品数量')
  if (!inForm.processes.length || inForm.processes.some(p => !p.processName || Number(p.qty) <= 0)) return ElMessage.warning('请填写加工工序、数量')
  saving.value = true
  try {
    const payload = {
      unitId: inForm.unitId,
      clientNo: inForm.clientNo,
      styleId: inForm.styleId,
      styleName: inForm.styleName,
      materialSource: inForm.materialSource,
      receiveDate: inForm.receiveDate,
      deliverDatePlan: inForm.deliverDatePlan,
      remark: inForm.remark,
      items: inForm.items.map(item => ({
        styleId: item.styleId || null,
        itemName: item.itemName,
        color: item.color,
        size: item.size,
        processScope: item.processScope,
        qty: item.qty,
        price: item.price || 0,
        remark: item.remark || ''
      })),
      materials: inForm.materials.map(m => ({
        materialId: m.materialId || null,
        materialCode: m.materialCode,
        materialName: m.materialName,
        spec: m.spec,
        unit: m.unit,
        qtyReceived: m.qtyReceived,
        quotaUse: m.quotaUse,
        lossRate: m.lossRate,
        remark: m.remark || ''
      })),
      processes: inForm.processes.map(p => ({
        processName: p.processName,
        qty: p.qty,
        price: p.price,
        remark: p.remark || ''
      }))
    }
    const response = await createInOrder(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('受托单创建成功')
    inDialog.value = false
    router.push('/outsourcing/in/' + response.data.data.id)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '保存失败')
  } finally { saving.value = false }
}

function openReceive(row) {
  receiveTarget.value = row
  receiveTargetNo.value = activeTab.value === 'out' ? row.outNo : row.inNo
  Object.assign(receiveForm, { qty: 0, date: today(), remark: '' })
  receiveDialog.value = true
}

async function submitReceive() {
  if (Number(receiveForm.qty) <= 0) return ElMessage.warning('请输入本次数量')
  saving.value = true
  try {
    const payload = { qty: receiveForm.qty, date: receiveForm.date, remark: receiveForm.remark }
    const response = activeTab.value === 'out'
      ? await receiveOutOrder(receiveTarget.value.id, payload)
      : await deliverInOrder(receiveTarget.value.id, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '登记失败')
    ElMessage.success('登记成功')
    receiveDialog.value = false
    await loadList()
    loadCounts()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '登记失败')
  } finally { saving.value = false }
}

onMounted(async () => {
  try {
    const [sup, sty, mat, uni, pro, ord] = await Promise.all([
      loadLookupData('suppliers'), loadLookupData('styles'), loadLookupData('materials'),
      loadLookupData('units'), loadLookupData('processes'), loadLookupData('orders')
    ])
    suppliers.value = sup || []
    styles.value = sty || []
    materials.value = mat || []
    units.value = uni || []
    processes.value = pro || []
    orders.value = ord || []
  } catch { /* 基础资料加载失败不阻塞列表 */ }
  loadList()
  loadCounts()
})
</script>

<style scoped>
.tab-count{font-size:12px;opacity:.8}
.flow-strip{padding:10px 14px;border-radius:10px;background:#f5f8fd;border:1px solid #e3ecf7;color:#4a5b70;font-size:13px;line-height:1.7}
.sub-text{margin-top:2px;color:#98a4b5;font-size:12px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.progress-bar{height:4px;margin-top:4px;border-radius:2px;background:#eef2f7;overflow:hidden}
.progress-bar i{display:block;height:100%;border-radius:2px;background:#409eff}
.grid3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:0 18px}
.picker-field{display:flex;gap:8px;width:100%;align-items:center}
.picker-field .el-input{flex:1;min-width:0}
.picker-field .el-button{flex-shrink:0}
.cell-picker :deep(.el-input__inner){cursor:pointer}
.process-check-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px 14px;margin-top:14px;max-height:320px;overflow:auto}
.process-stage{margin-left:4px;font-size:12px;color:#909399}
@media(max-width:1050px){.grid3{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:680px){.grid3{grid-template-columns:1fr}}
</style>