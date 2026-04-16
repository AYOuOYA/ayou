<template>
  <div class="app-layout">
    <aside v-if="showSidebar" class="sidebar">
      <div class="brand">
        <div class="logo-wrapper">
          <svg width="32" height="32" viewBox="0 0 32 32" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M16 3L27.2583 9.5V22.5L16 29L4.74167 22.5V9.5L16 3Z" fill="url(#lumina_gradient)" />
            <path d="M16 8L22.9282 12V20L16 24L9.0718 20V12L16 8Z" fill="white" fill-opacity="0.3"/>
            <defs>
              <linearGradient id="lumina_gradient" x1="4.74167" y1="3" x2="28.5" y2="28.5" gradientUnits="userSpaceOnUse">
                <stop stop-color="#3b82f6"/> <stop offset="1" stop-color="#8b5cf6"/> </linearGradient>
            </defs>
          </svg>
        </div>
        <div class="brand-text">
          <span class="brand-name">Lumina</span>
          <span class="brand-tagline">SMART INSIGHT</span>
        </div>
      </div>

      <nav class="menu">
        <router-link to="/home" class="menu-item">
          <i class="icon">🏠</i>
          <span>个人主页</span>
        </router-link>

        <div class="menu-group-title">邮件管理</div>
        <router-link to="/email/send" class="menu-item">
          <i class="icon">✎</i>
          <span>发邮件</span>
        </router-link>
        <router-link to="/email/inbox" class="menu-item">
          <i class="icon">📥</i>
          <span>收件箱</span>
        </router-link>
        <router-link to="/email/list" class="menu-item">
          <i class="icon">📁</i>
          <span>邮件记录</span>
        </router-link>
        <router-link to="/email/trash" class="menu-item">
          <i class="icon">🗑️</i>
          <span>垃圾箱</span>
        </router-link>

        <div class="menu-group-title highlight">商机智能挖掘</div>
        <router-link to="/opportunity/list" class="menu-item special">
          <i class="icon">🔍</i>
          <span>商机管理</span>
        </router-link>
        <router-link to="/opportunity/report" class="menu-item">
          <i class="icon">📈</i>
          <span>数据报告</span>
        </router-link>

        <div class="menu-group-title">资源与设置</div>
        <router-link to="/customer/list" class="menu-item">
          <i class="icon">👥</i>
          <span>联系人管理</span>
        </router-link>
        <router-link to="/account/security" class="menu-item">
          <i class="icon">🛡️</i>
          <span>账号与安全</span>
        </router-link>

        <div class="menu-divider"></div>

        <div class="menu-item logout" @click="handleLogout" style="cursor: pointer;">
          <i class="icon">🚪</i>
          <span>退出登录</span>
        </div>
      </nav>
    </aside>

    <main class="main-body" :class="{ 'no-sidebar': !showSidebar }">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessageBox, ElMessage } from 'element-plus';

const route = useRoute();
const router = useRouter();

const showSidebar = computed(() => {
  const hideOnPages = ['LoginPage', 'RegisterPage'];
  return route.name && !hideOnPages.includes(route.name);
});

const handleLogout = () => {
  ElMessageBox.confirm('确定要退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.clear();
    sessionStorage.clear();
    router.push('/login');
    ElMessage.success('已安全退出');
  }).catch(() => {});
};
</script>

<style>
/* 基础重置 */
* { margin: 0; padding: 0; box-sizing: border-box; }

:root {
  --sidebar-width: 260px;
  --primary-color: #3b82f6; /* 调亮了一点点，更符合 Lumina 气质 */
  --bg-color: #f8fafc;
  --text-main: #0f172a; /* 更深的颜色提升对比度 */
  --text-muted: #64748b;
  --sidebar-bg: #ffffff;
}

body {
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  background-color: var(--bg-color);
  color: var(--text-main);
  overflow: hidden;
}

.app-layout { display: flex; height: 100vh; width: 100vw; }

.sidebar {
  width: var(--sidebar-width);
  background: var(--sidebar-bg);
  border-right: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  z-index: 100;
}

/* ⭐ 品牌区样式优化 */
.brand {
  padding: 32px 24px;
  display: flex;
  align-items: center;
  gap: 14px;
}

.logo-wrapper {
  flex-shrink: 0;
  filter: drop-shadow(0 4px 12px rgba(59, 130, 246, 0.25));
}

.brand-text {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.brand-name {
  font-size: 1.4rem;
  font-weight: 800;
  color: var(--text-main);
  letter-spacing: -0.5px;
  line-height: 1.1;
}

.brand-tagline {
  font-size: 0.65rem;
  font-weight: 700;
  color: var(--primary-color);
  text-transform: uppercase;
  letter-spacing: 1.2px;
  margin-top: 2px;
  opacity: 0.8;
}

.menu { flex: 1; padding: 0 16px; overflow-y: auto; }

.menu-group-title {
  padding: 24px 12px 10px;
  font-size: 11px;
  font-weight: 700;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.menu-group-title.highlight { color: var(--primary-color); }

.menu-item {
  display: flex;
  align-items: center;
  padding: 10px 16px;
  margin-bottom: 4px;
  text-decoration: none;
  color: var(--text-main);
  border-radius: 12px; /* 圆角加大一点点 */
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.menu-item:hover {
  background: #f1f5f9;
  transform: translateX(4px);
}

.menu-item.router-link-active {
  background: #eff6ff;
  color: var(--primary-color);
  font-weight: 600;
}

.menu-item.special.router-link-active {
  background: var(--primary-color);
  color: white;
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.3);
}

/* 对齐修复 */
.menu-item .icon {
  margin-right: 12px;
  font-style: normal;
  font-size: 18px;
  width: 24px;
  display: inline-flex;
  justify-content: center;
  align-items: center;
}

.menu-divider { height: 1px; background: #f1f5f9; margin: 15px 12px; }

.logout { margin-bottom: 24px; color: #ef4444; }
.logout:hover { background: #fef2f2 !important; }

.main-body { flex: 1; overflow-y: auto; background-color: var(--bg-color); }

.menu::-webkit-scrollbar { width: 4px; }
.menu::-webkit-scrollbar-thumb { background: #e2e8f0; border-radius: 10px; }
</style>