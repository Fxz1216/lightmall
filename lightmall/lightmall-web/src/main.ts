import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import {
  Search,
  ShoppingCart,
  Bell,
  Lightning,
  Phone,
  Lock,
  Message,
} from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

import App from './App.vue'
import router from './router'
import './assets/styles/global.scss'

const app = createApp(App)

// 仅注册项目实际使用的 Element Plus 图标(避免全量注册导致打包体积膨胀)
const usedIcons = { Search, ShoppingCart, Bell, Lightning, Phone, Lock, Message }
for (const [key, component] of Object.entries(usedIcons)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
