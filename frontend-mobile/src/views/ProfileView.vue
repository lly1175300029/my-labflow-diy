<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { showConfirmDialog, showSuccessToast } from "vant";
import { api } from "@/api";
import type { Reservation } from "@/api/types";
import { auth, clearAuth, setUser } from "@/stores/auth";

const router = useRouter();
const loading = ref(false);
const reservations = ref<Reservation[]>([]);

const displayName = computed(() => auth.user?.realName || auth.user?.username || "同学");
const avatarText = computed(() => displayName.value.slice(0, 1));
const pendingCount = computed(() => reservations.value.filter((item) => item.auditStatus === 0).length);
const approvedCount = computed(() => reservations.value.filter((item) => item.auditStatus === 1).length);

async function refresh() {
  loading.value = true;
  try {
    const [latest, list] = await Promise.all([api.getMe(), api.getMyReservations()]);
    setUser(latest);
    reservations.value = list;
    showSuccessToast("账号信息已刷新");
  } catch {
    // 错误提示由拦截器统一显示
  } finally {
    loading.value = false;
  }
}

async function logout() {
  try {
    await showConfirmDialog({
      title: "退出登录",
      message: "确定要退出 My LabFlow 学生端吗？退出后需要重新输入账号密码登录。",
      confirmButtonText: "退出登录",
      cancelButtonText: "再想想",
      confirmButtonColor: "#d05c52",
    });
  } catch {
    return;
  }
  clearAuth();
  showSuccessToast("已退出登录");
  await router.replace("/login");
}

onMounted(async () => {
  try {
    const [latest, list] = await Promise.all([api.getMe(), api.getMyReservations()]);
    setUser(latest);
    reservations.value = list;
  } catch {
    // 本地已有缓存用户，可继续展示；接口错误由拦截器提示
  }
});
</script>

<template>
  <div class="me-page">
    <header class="me-head"><p class="eyebrow">MY ACCOUNT</p><h1>我的</h1></header>

    <section class="me-hero">
      <div class="me-avatar">{{ avatarText }}</div>
      <div class="me-main"><h2>{{ displayName }}</h2><p>@{{ auth.user?.username || "-" }} <i>·</i> 学生账号</p></div>
      <span class="me-badge"><van-icon name="passed" /> 已登录</span>
    </section>

    <section class="stat-row">
      <button type="button" class="mini-stat" @click="router.push('/reservations')"><strong>{{ reservations.length }}</strong><small>全部预约</small></button>
      <button type="button" class="mini-stat amber" @click="router.push('/reservations')"><strong>{{ pendingCount }}</strong><small>待审核</small></button>
      <button type="button" class="mini-stat green" @click="router.push('/reservations')"><strong>{{ approvedCount }}</strong><small>已通过</small></button>
    </section>

    <section class="section-label">账号信息</section>
    <van-cell-group inset class="cell-group">
      <van-cell title="姓名" :value="auth.user?.realName || '-'" icon="contact-o" />
      <van-cell title="登录账号" :value="auth.user?.username || '-'" icon="user-o" />
      <van-cell title="账号角色" value="学生" icon="coupon-o" />
      <van-cell title="账号状态" :value="auth.user?.status === 1 ? '启用' : '禁用'" icon="shield-o" />
      <van-cell title="创建时间" :value="auth.user?.createTime || '-'" icon="clock-o" />
    </van-cell-group>

    <section class="section-label">常用功能</section>
    <van-cell-group inset class="cell-group">
      <van-cell title="我的预约" label="查看审核进度、取消待审核预约" icon="orders-o" is-link @click="router.push('/reservations')" />
      <van-cell title="刷新账号信息" :label="loading ? '正在读取最新资料...' : '从服务器重新获取当前账号资料'" icon="replay" is-link @click="refresh" />
    </van-cell-group>

    <div class="security-note"><van-icon name="shield-o" /><p>学生账号只能登录 H5 学生端。如需修改姓名、重置密码或处理账号异常，请联系管理员。</p></div>

    <van-button class="logout-button" round block plain type="danger" @click="logout">退出登录</van-button>
    <p class="foot-note">My LabFlow · 学生移动端</p>
  </div>
</template>

<style scoped>
.me-page { padding: 25px 0 19px; }
.me-head { padding: 3px 20px 18px; }
.eyebrow { margin: 0 0 6px; color: #21865a; font-size: 9px; font-weight: 700; letter-spacing: 1.8px; }
.me-head h1 { margin: 0; color: #1a3224; font-size: 25px; font-weight: 700; letter-spacing: -0.6px; }
.me-hero { display: flex; align-items: center; gap: 12px; margin: 0 17px; padding: 18px 16px; border-radius: 18px; color: #fff; background: radial-gradient(circle at 93% 6%, rgba(173, 243, 201, 0.27), transparent 32%), linear-gradient(130deg, #104e34 0%, #16794b 61%, #1d865b 100%); box-shadow: 0 12px 26px rgba(17, 85, 52, 0.17); }
.me-avatar { display: grid; place-items: center; width: 48px; height: 48px; flex: none; border: 2px solid rgba(224, 255, 237, 0.45); border-radius: 15px; color: #14673f; background: #ddf8e8; font-size: 21px; font-weight: 700; }
.me-main { flex: 1; min-width: 0; }
.me-main h2 { margin: 0; font-size: 18px; font-weight: 650; }
.me-main p { margin: 5px 0 0; color: rgba(231, 254, 241, 0.7); font-size: 10px; }
.me-main i { margin: 0 3px; font-style: normal; color: rgba(216, 249, 231, 0.48); }
.me-badge { display: inline-flex; align-items: center; gap: 3px; flex: none; padding: 4px 7px; border: 1px solid rgba(212, 252, 229, 0.2); border-radius: 999px; color: #c7f3d9; background: rgba(8, 52, 32, 0.19); font-size: 9px; }
.stat-row { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 9px; margin: 12px 17px 2px; }
.mini-stat { display: flex; flex-direction: column; align-items: flex-start; padding: 11px 12px 10px; border: 1px solid #e1ece4; border-radius: 13px; background: #fff; text-align: left; cursor: pointer; }
.mini-stat strong { color: #24694b; font-size: 21px; line-height: 1.3; font-weight: 700; }
.mini-stat.amber strong { color: #b17b24; }
.mini-stat.green strong { color: #16794b; }
.mini-stat small { color: #899b90; font-size: 10px; }
.section-label { margin: 21px 21px 9px; color: #6c8978; font-size: 11px; font-weight: 600; letter-spacing: 0.3px; }
.cell-group { margin: 0 17px !important; border: 1px solid #e1ece4; border-radius: 15px !important; overflow: hidden; box-shadow: 0 3px 14px rgba(26, 75, 46, 0.03); }
.cell-group :deep(.van-cell) { padding: 12px 14px; background: #fff; }
.cell-group :deep(.van-cell__title) { color: #365743; font-size: 12px; }
.cell-group :deep(.van-cell__label) { margin-top: 3px; color: #98a89e; font-size: 10px; }
.cell-group :deep(.van-cell__value) { color: #789081; font-size: 11px; }
.cell-group :deep(.van-cell__left-icon) { margin-right: 8px; color: #7da88e; font-size: 17px; }
.cell-group :deep(.van-cell::after) { left: 14px; right: 14px; border-color: #edf3ee; }
.security-note { display: flex; gap: 7px; align-items: flex-start; margin: 15px 21px; color: #8b9f92; font-size: 10px; line-height: 1.7; }
.security-note :deep(.van-icon) { flex: none; margin-top: 2px; color: #75a388; font-size: 14px; }
.security-note p { margin: 0; }
.logout-button { height: 42px; margin: 18px 17px 0; width: calc(100% - 34px); font-size: 13px; }
.foot-note { margin: 15px 0 0; text-align: center; color: #a4b2a9; font-size: 10px; }
</style>