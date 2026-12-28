<script setup lang="ts">
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";
import { Calendar, ArrowDown, DataAnalysis, OfficeBuilding, SwitchButton, UserFilled, Tickets, User } from "@element-plus/icons-vue";
import { auth, clearAuth } from "@/stores/auth";

const route = useRoute();
const router = useRouter();
const menus = [
  { path: "/dashboard", title: "首页概览", icon: DataAnalysis },
  { path: "/labs", title: "机房管理", icon: OfficeBuilding },
  { path: "/fixed-schedules", title: "固定课程时段", icon: Calendar },
  { path: "/reservations", title: "预约管理", icon: Tickets },
  { path: "/users", title: "用户管理", icon: User },
  { path: "/profile", title: "个人中心", icon: UserFilled },
];
const pageTitle = computed(() => String(route.meta.title || "首页概览"));

async function logout() {
  try {
    await ElMessageBox.confirm("确定要退出 My LabFlow 管理后台吗？", "退出登录", {
      confirmButtonText: "退出登录",
      cancelButtonText: "再想想",
      type: "warning",
    });
  } catch {
    return;
  }
  clearAuth();
  await router.replace("/login");
}
</script>

<template>
  <el-container class="admin-layout">
    <el-aside width="232px" class="sidebar">
      <div class="sidebar-brand">
        <span class="brand-mark">ML</span>
        <div>
          <div class="brand-name">My LabFlow</div>
          <div class="brand-sub">ADMIN CONSOLE</div>
        </div>
      </div>

      <div class="nav-label">工作台</div>
      <el-menu :default-active="route.path" router class="side-menu">
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-spacer"></div>
      <div class="sidebar-note">
        <span class="note-pulse"></span>
        <div><strong>学习项目 · 正在生长</strong><p>当前：PC 管理后台六个页面已完成</p></div>
      </div>
      <div class="sidebar-foot"><span>Spring Boot 3</span><b>·</b><span>端口 8081</span></div>
    </el-aside>

    <el-container class="content-shell">
      <el-header class="topbar">
        <div class="topbar-left">
          <span class="crumb">My LabFlow</span><span class="crumb-sep">/</span><strong>{{ pageTitle }}</strong>
        </div>
        <div class="topbar-right">
          <span class="env-pill"><i></i>本地环境</span>
          <el-dropdown trigger="click">
            <button class="user-chip" type="button">
              <span class="user-avatar"><el-icon><UserFilled /></el-icon></span>
              <span class="user-meta"><strong>{{ auth.user?.realName || "管理员" }}</strong><em>{{ auth.user?.username || "liluyao" }}</em></span>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item :icon="UserFilled" @click="router.push('/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item :icon="SwitchButton" @click="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-area">
        <router-view v-slot="{ Component }">
          <transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.admin-layout { height: 100vh; background: var(--lab-bg); }
.sidebar { position: relative; z-index: 3; display: flex; flex-direction: column; padding: 28px 15px 18px; color: #e9f8ef; background: radial-gradient(circle at 20% 4%, rgba(137, 231, 178, 0.16), transparent 28%), linear-gradient(180deg, #103f2b 0%, #0e3526 58%, #102f23 100%); box-shadow: 4px 0 24px rgba(10, 47, 30, 0.08); }
.sidebar-brand { display: flex; align-items: center; gap: 11px; padding: 0 10px 33px; }
.brand-mark { display: grid; place-items: center; width: 38px; height: 38px; border-radius: 12px; background: #d8f8e4; color: #12603c; font-size: 13px; font-weight: 800; letter-spacing: -0.5px; }
.brand-name { font-size: 16px; font-weight: 700; letter-spacing: 0.1px; }
.brand-sub { margin-top: 4px; font-size: 8px; letter-spacing: 1.8px; color: rgba(217, 255, 233, 0.48); }
.nav-label { padding: 0 13px 10px; color: rgba(209, 240, 221, 0.43); font-size: 10px; font-weight: 600; letter-spacing: 1.6px; }
.side-menu { border: none; background: transparent; }
.side-menu :deep(.el-menu-item) { height: 46px; margin-bottom: 6px; padding: 0 14px !important; color: rgba(228, 250, 236, 0.68); border-radius: 10px; font-size: 13px; letter-spacing: 0.2px; }
.side-menu :deep(.el-menu-item .el-icon) { margin-right: 10px; font-size: 17px; }
.side-menu :deep(.el-menu-item:hover) { background: rgba(255, 255, 255, 0.075); color: #fff; }
.side-menu :deep(.el-menu-item.is-active) { background: linear-gradient(100deg, #2aa66d, #1f8658); color: #fff; font-weight: 600; box-shadow: 0 8px 18px rgba(8, 38, 25, 0.23); }
.sidebar-spacer { flex: 1; }
.sidebar-note { display: flex; gap: 10px; align-items: flex-start; margin: 0 3px 18px; padding: 13px 12px; border: 1px solid rgba(175, 237, 199, 0.13); background: rgba(255, 255, 255, 0.05); border-radius: 12px; }
.note-pulse { width: 7px; height: 7px; margin-top: 5px; flex: none; border-radius: 50%; background: #7be2a6; box-shadow: 0 0 0 4px rgba(123, 226, 166, 0.11); }
.sidebar-note strong { display: block; font-size: 11px; font-weight: 600; color: #d2f5df; }
.sidebar-note p { margin: 4px 0 0; font-size: 10px; color: rgba(213, 243, 223, 0.51); line-height: 1.5; }
.sidebar-foot { padding: 0 9px; display: flex; gap: 7px; color: rgba(216, 248, 227, 0.34); font-size: 10px; letter-spacing: 0.3px; }
.sidebar-foot b { font-weight: 400; opacity: 0.6; }
.content-shell { min-width: 0; }
.topbar { height: 74px; display: flex; align-items: center; justify-content: space-between; padding: 0 36px; background: rgba(255, 255, 255, 0.82); border-bottom: 1px solid #e6eee8; backdrop-filter: blur(10px); }
.topbar-left { display: flex; align-items: center; gap: 9px; font-size: 12px; }
.crumb { color: #8a9a90; }
.crumb-sep { color: #c4d1c9; }
.topbar-left strong { color: #24392d; font-weight: 600; }
.topbar-right { display: flex; align-items: center; gap: 18px; }
.env-pill { display: inline-flex; align-items: center; gap: 6px; padding: 5px 10px; color: #3e7859; background: #eff8f1; border: 1px solid #d9ebe0; border-radius: 999px; font-size: 11px; }
.env-pill i { display: block; width: 6px; height: 6px; border-radius: 50%; background: #3cac78; }
.user-chip { display: flex; align-items: center; gap: 9px; padding: 5px 0 5px 8px; background: transparent; border: none; cursor: pointer; text-align: left; }
.user-avatar { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; background: #e9f5ed; color: #16794b; font-size: 16px; }
.user-meta { display: flex; flex-direction: column; line-height: 1.4; }
.user-meta strong { font-size: 12px; color: #24392d; font-weight: 600; }
.user-meta em { font-size: 10px; color: #93a198; font-style: normal; }
.user-arrow { margin-left: 3px; color: #98a89e; font-size: 12px; }
.main-area { padding: 0; overflow-y: auto; background: var(--lab-bg); }
.page-fade-enter-active, .page-fade-leave-active { transition: opacity 0.16s ease, transform 0.16s ease; }
.page-fade-enter-from { opacity: 0; transform: translateY(5px); }
.page-fade-leave-to { opacity: 0; transform: translateY(-3px); }
</style>