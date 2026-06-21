import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/el-message.css'
import 'element-plus/theme-chalk/el-message-box.css'
import 'element-plus/theme-chalk/el-notification.css'
// 按需注册实际使用的图标，避免打包所有 Element Plus 图标（数百个）
import {
  Plus,
  Search,
  Refresh,
  RefreshLeft,
  Warning,
  Download,
  Printer,
  SwitchButton,
  DataBoard,
  Reading,
  OfficeBuilding,
  Collection,
  Location,
  SetUp,
  User,
  Lock,
  CirclePlus,
  Money,
  Tickets,
  TrendCharts,
  Avatar,
  Setting,
  Document,
  Key,
  Box,
  UserFilled
} from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import './assets/styles.css'

const app = createApp(App)
app.config.errorHandler = (error, _instance, info) => {
  console.error(`Vue error (${info})`, error)
}
window.addEventListener('unhandledrejection', (event) => {
  event.preventDefault()
  const reason = event.reason
  if (reason !== 'cancel' && reason !== 'close') console.error('Unhandled request error', reason)
})
const icons = {
  Plus,
  Search,
  Refresh,
  RefreshLeft,
  Warning,
  Download,
  Printer,
  SwitchButton,
  DataBoard,
  Reading,
  OfficeBuilding,
  Collection,
  Location,
  SetUp,
  User,
  Lock,
  CirclePlus,
  Money,
  Tickets,
  TrendCharts,
  Avatar,
  Setting,
  Document,
  Key,
  Box,
  UserFilled
}
for (const [key, component] of Object.entries(icons)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(router)
app.mount('#app')
