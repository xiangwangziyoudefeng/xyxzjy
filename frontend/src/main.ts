import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import VueLazyLoad from 'vue3-lazyload'

import App from './App.vue'
import fallbackImage from '@/assets/images/goods-placeholder.svg'
import router from './router'
import { pinia } from './stores'
import './styles/tokens.css'
import './styles/main.css'

createApp(App)
  .use(pinia)
  .use(router)
  .use(ElementPlus)
  .use(VueLazyLoad, {
    loading: fallbackImage,
    error: fallbackImage,
    observerOptions: { rootMargin: '240px 0px', threshold: 0.01 },
    delay: 60,
    log: false,
  })
  .mount('#app')
