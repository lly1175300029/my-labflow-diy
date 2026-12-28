<script setup lang="ts">
import { computed, ref } from "vue";
import { ElMessage } from "element-plus";
import { Lock, Refresh, UserFilled } from "@element-plus/icons-vue";
import { api } from "@/api";
import { auth, setUser } from "@/stores/auth";

const loading = ref(false);
const user = computed(() => auth.user);
const avatarText = computed(() => {
  const name = user.value?.realName || user.value?.username || "管";
  return name.slice(0, 1);
});

async function refreshMe() {
  loading.value = true;
  try {
    const latest = await api.getMe();
    setUser(latest);
    ElMessage.success("账号信息已刷新");
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="profile-page">
    <section class="page-head">
      <div>
        <p class="eyebrow">MY ACCOUNT</p>
        <h1>个人中心</h1>
        <p class="desc">查看当前登录管理员的基本信息与权限说明。</p>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="refreshMe">刷新账号信息</el-button>
    </section>

    <section class="profile-hero">
      <div class="hero-avatar">{{ avatarText }}</div>
      <div class="hero-info">
        <p class="hero-kicker">ADMINISTRATOR</p>
        <h2>{{ user?.realName || "管理员" }}</h2>
        <div class="hero-meta">
          <span>@{{ user?.username || "liluyao" }}</span>
          <i></i>
          <span class="role-badge"><el-icon><UserFilled /></el-icon>管理员</span>
        </div>
      </div>
      <div class="hero-status"><span class="pulse"></span>账号正常 · 已登录</div>
    </section>

    <div class="info-grid">
      <section class="page-card info-card">
        <header><h3>基本信息</h3><p>来自 <code>GET /api/user/info</code>，以 JWT 登录身份为准</p></header>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户 ID">#{{ user?.id ?? "-" }}</el-descriptions-item>
          <el-descriptions-item label="登录账号">{{ user?.username || "-" }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ user?.realName || "-" }}</el-descriptions-item>
          <el-descriptions-item label="角色">{{ user?.role === 1 ? "管理员（PC 后台）" : "学生（H5 端）" }}</el-descriptions-item>
          <el-descriptions-item label="账号状态">{{ user?.status === 1 ? "启用" : "禁用" }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ user?.createTime || "-" }}</el-descriptions-item>
        </el-descriptions>
      </section>

      <aside class="side-stack">
        <section class="page-card side-card">
          <span class="side-icon green"><el-icon><UserFilled /></el-icon></span>
          <h3>当前账号权限</h3>
          <ul>
            <li>查看首页统计数据与图表</li>
            <li>管理机房与固定课程时段</li>
            <li>审核、驳回、导出台账预约记录</li>
            <li>新增、编辑、禁用学生账号并重置密码</li>
          </ul>
        </section>
        <section class="page-card side-card warm">
          <span class="side-icon amber"><el-icon><Lock /></el-icon></span>
          <h3>账号安全提示</h3>
          <ul>
            <li>JWT 默认有效期为 24 小时，退出登录会清除本机登录状态</li>
            <li>管理员密码由另一位管理员在「用户管理」中重置</li>
            <li>不能禁用当前登录账号，也不能禁用最后一名管理员</li>
          </ul>
        </section>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.profile-page { padding: 30px 36px 40px; min-height: 100%; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 21px; }
.eyebrow { margin: 0 0 8px; color: #1d8757; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
h1 { margin: 0; color: #18291f; font-size: 27px; line-height: 1.35; font-weight: 700; letter-spacing: -0.5px; }
.desc { margin: 9px 0 0; color: #7d8d83; font-size: 13px; line-height: 1.7; }
.profile-hero { position: relative; overflow: hidden; display: flex; align-items: center; gap: 19px; margin-bottom: 20px; padding: 27px 30px; border-radius: 18px; color: #fff; background: radial-gradient(circle at 88% 20%, rgba(168, 240, 197, 0.23), transparent 27%), linear-gradient(115deg, #104d33, #16794b 60%, #1e855b); box-shadow: 0 14px 35px rgba(15, 94, 58, 0.2); }
.profile-hero::after { content: ""; position: absolute; right: -35px; bottom: -100px; width: 280px; height: 280px; border: 1px solid rgba(229, 255, 240, 0.16); border-radius: 50%; box-shadow: 0 0 0 34px rgba(255, 255, 255, 0.025), 0 0 0 70px rgba(255, 255, 255, 0.018); }
.hero-avatar { position: relative; z-index: 1; display: grid; place-items: center; width: 76px; height: 76px; flex: none; border: 3px solid rgba(233, 255, 243, 0.48); border-radius: 22px; color: #146a42; background: #e4f9ed; font-size: 32px; font-weight: 700; }
.hero-info { position: relative; z-index: 1; }
.hero-kicker { margin: 0 0 5px; color: #aee7c5; font-size: 9px; font-weight: 700; letter-spacing: 2.3px; }
.hero-info h2 { margin: 0; font-size: 25px; font-weight: 650; letter-spacing: 0.2px; }
.hero-meta { display: flex; align-items: center; gap: 9px; margin-top: 6px; color: rgba(229, 253, 239, 0.71); font-size: 12px; }
.hero-meta i { width: 3px; height: 3px; border-radius: 50%; background: rgba(228, 253, 238, 0.48); }
.role-badge { display: inline-flex; align-items: center; gap: 4px; font-size: 11px; }
.hero-status { position: relative; z-index: 1; display: inline-flex; align-items: center; gap: 8px; margin-left: auto; padding: 7px 12px; border: 1px solid rgba(208, 249, 224, 0.22); border-radius: 999px; background: rgba(8, 52, 32, 0.22); color: #d2f5df; font-size: 11px; white-space: nowrap; }
.pulse { width: 6px; height: 6px; border-radius: 50%; background: #95efb9; box-shadow: 0 0 0 4px rgba(149, 239, 185, 0.12); }
.info-grid { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(300px, 0.8fr); gap: 20px; align-items: start; }
.info-card { padding: 22px 23px 24px; }
.info-card header h3, .side-card h3 { margin: 0; color: #263e2f; font-size: 14px; font-weight: 650; }
.info-card header p { margin: 6px 0 19px; color: #96a49c; font-size: 11px; }
.info-card header code { padding: 2px 5px; border-radius: 4px; background: #edf4ef; color: #557565; font-family: "Consolas", monospace; font-size: 10px; }
.info-card :deep(.el-descriptions) { font-size: 12px; }
.info-card :deep(.el-descriptions__label) { color: #86968c !important; font-size: 11px; font-weight: 500 !important; background: #f7faf8 !important; }
.info-card :deep(.el-descriptions__content) { color: #324c3b !important; font-size: 12px !important; }
.side-stack { display: grid; gap: 16px; }
.side-card { padding: 20px 21px 19px; }
.side-icon { display: grid; place-items: center; width: 34px; height: 34px; margin-bottom: 13px; border-radius: 10px; font-size: 17px; }
.side-icon.green { color: #16794b; background: #e8f6ee; }
.side-icon.amber { color: #a97a2d; background: #fbf3e5; }
.side-card h3 { margin-bottom: 10px; }
.side-card ul { margin: 0; padding: 0; list-style: none; }
.side-card li { position: relative; padding: 3px 0 3px 13px; color: #7a8d80; font-size: 11px; line-height: 1.8; }
.side-card li::before { content: ""; position: absolute; left: 0; top: 12px; width: 4px; height: 4px; border-radius: 50%; background: #6bb48d; }
@media (max-width: 1120px) { .profile-page { padding-left: 24px; padding-right: 24px; } .info-grid { grid-template-columns: 1fr; } }
</style>