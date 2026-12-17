import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles.css'

// 全局使用中文语言包，分页、日期选择器等 Element Plus 组件显示中文
createApp(App).use(router).use(ElementPlus, { locale: zhCn }).mount('#app')
