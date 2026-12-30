<template>
  <section class="workspace-page">
    <div class="page-heading">
      <div>
        <h1 class="page-title">{{ definition.title }}</h1>
        <p class="page-desc">{{ definition.description }}</p>
      </div>
      <el-tag type="info" effect="plain">{{ tabs.length }} 个子模块</el-tag>
    </div>

    <div class="workspace-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        class="workspace-tab"
        :class="{ active: activeKey === tab.key }"
        @click="setTab(tab.key)"
      >
        <el-icon><component :is="iconMap[tab.icon]" /></el-icon>
        <span>{{ tab.label }}</span>
      </button>
    </div>

    <el-empty v-if="!tabs.length" description="当前角色没有该工作区的访问权限" />
    <CodeRulePanel v-else-if="activeKey === 'code-rules'" />
    <component :is="customView" v-else-if="customView" />
    <CrudPanel v-else-if="activeConfig" :key="activeKey" :config="activeConfig" />
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Box, Collection, Connection, CreditCard, Document, Files, Goods, Grid, Key,
  List, OfficeBuilding, Postcard, SetUp, Tickets, Tools, User, UserFilled
} from '@element-plus/icons-vue'
import CrudPanel from '../components/CrudPanel.vue'
import CodeRulePanel from '../components/CodeRulePanel.vue'
import WageReportEntryView from './WageReportEntryView.vue'
import MyReportView from './MyReportView.vue'
import PurchaseReceiptView from './PurchaseReceiptView.vue'
import ReimbursementView from './ReimbursementView.vue'
import FinanceWageView from './FinanceWageView.vue'
import SysConfigView from './SysConfigView.vue'
import ApprovalFlowView from './ApprovalFlowView.vue'
import DeviceDispatchRecordsView from './DeviceDispatchRecordsView.vue'
import DeviceRepairRecordsView from './DeviceRepairRecordsView.vue'
import MatterView from './MatterView.vue'
import StockView from './StockView.vue'
import { getWorkspaceConfig, workspaceDefinitions } from '../config/workspaceConfigs'
import { allowedWorkspaceTabs } from '../utils/permissions'

const props = defineProps({
  workspace: { type: String, required: true }
})

// 工作区内不以通用 CRUD 渲染的自定义页签。
const customViews = {
  'wage-my-report': MyReportView,
  'wage-report-entry': WageReportEntryView,
  'purchase-receipts': PurchaseReceiptView,
  'finance-reimbursements': ReimbursementView,
  'finance-wage-bills': FinanceWageView,
  'sys-config': SysConfigView,
  'approval-flows': ApprovalFlowView,
  'device-dispatches': DeviceDispatchRecordsView,
  'device-repairs': DeviceRepairRecordsView,
  'misc-orders': MatterView,
  'stocks': StockView
}

const route = useRoute()
const router = useRouter()
const definition = computed(() => workspaceDefinitions[props.workspace])
const tabs = computed(() => allowedWorkspaceTabs(props.workspace, definition.value?.tabs || []))
const activeKey = computed(() => {
  const requested = String(route.query.tab || '')
  return tabs.value.some(tab => tab.key === requested)
    ? requested
    : tabs.value[0]?.key
})
const activeConfig = computed(() => getWorkspaceConfig(props.workspace, activeKey.value))
const customView = computed(() => customViews[activeKey.value] || null)
const iconMap = {
  Box, Collection, Connection, CreditCard, Document, Files, Goods, Grid, Key,
  List, OfficeBuilding, Postcard, SetUp, Tickets, Tools, User, UserFilled
}

// 切换工作区内当前显示的业务模块页签。
function setTab(key) {
  router.replace({ path: route.path, query: { tab: key } })
}
</script>
