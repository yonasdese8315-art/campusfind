import { createApp } from 'vue'
import './style.css'
import './assets/campusfin-theme.css'
import './assets/design-system.css'
import App from './App.vue'
import router from './router'

// Keep the CampusFind page canvas light on every route and after a full refresh.
try {
    window.localStorage.removeItem('campusfind-theme')
} catch {
    // Storage can be unavailable in restricted browser contexts.
}
document.documentElement.classList.remove('dark-mode')

createApp(App)
    .use(router)
    .mount('#app')
