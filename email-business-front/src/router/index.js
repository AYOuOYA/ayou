import { createRouter, createWebHistory } from 'vue-router'
import LoginPage from '../views/LoginPage.vue'
import RegisterPage from '../views/RegisterPage.vue'
import MyHome from '../views/MyHome.vue'
import EmailSend from '../views/EmailSend.vue'
import EmailList from '../views/EmailList.vue'
import EmailInbox from '../views/EmailInbox.vue'
import EmailTrash from '../views/EmailTrash.vue'
import AccountSecurity from '../views/AccountSecurity.vue'

// --- 新增核心模块的导入 ---
import OpportunityList from '../views/OpportunityList.vue'
// ⭐ 已修改：由 OpportunityReport 改为 DataReport
import DataReport from '../views/DataReport.vue'
import CustomerList from '../views/CustomerList.vue'

const routes = [
    {
        path: '/',
        redirect: '/login'
    },
    {
        path: '/login',
        name: 'LoginPage',
        component: LoginPage
    },
    {
        path: '/register',
        name: 'RegisterPage',
        component: RegisterPage
    },
    {
        path: '/home',
        name: 'MyHome',
        component: MyHome
    },
    // --- 邮件管理组 ---
    {
        path: '/email/send',
        name: 'EmailSend',
        component: EmailSend
    },
    {
        path: '/email/inbox',
        name: 'EmailInbox',
        component: EmailInbox
    },
    {
        path: '/email/list',
        name: 'EmailList',
        component: EmailList
    },
    {
        path: '/email/trash',
        name: 'EmailTrash',
        component: EmailTrash
    },
    // --- 智能挖掘组 (核心亮点) ---
    {
        path: '/opportunity/list',
        name: 'OpportunityList',
        component: OpportunityList
    },
    {
        // ⭐ 已修改：组件名同步改为 DataReport
        path: '/opportunity/report',
        name: 'DataReport',
        component: DataReport
    },
    // --- 资源管理组 ---
    {
        path: '/customer/list',
        name: 'CustomerList',
        component: CustomerList
    },
    // --- 系统设置 ---
    {
        path: '/account/security',
        name: 'AccountSecurity',
        component: AccountSecurity
    }
]

const router = createRouter({
    history: createWebHistory('/'),
    routes,
    scrollBehavior() {
        return { top: 0 }
    }
})

/**
 * 路由守卫：校验登录状态
 */
router.beforeEach((to, from, next) => {
    const user = localStorage.getItem('user');
    // 如果没有用户信息且访问的不是登录/注册页，则重定向到登录
    if (to.path !== '/login' && to.path !== '/register' && !user) {
        next('/login');
    } else {
        next();
    }
})

export default router