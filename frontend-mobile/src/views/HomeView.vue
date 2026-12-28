<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { api } from "@/api";
import type { Lab, Reservation } from "@/api/types";
import { auth } from "@/stores/auth";

const router = useRouter();
const labs = ref<Lab[]>([]);
const reservations = ref<Reservation[]>([]);
const loading = ref(true);
const loadError = ref(false);

const displayName = computed(() => auth.user?.realName || auth.user?.username || "同学");
const avatarText = computed(() => displayName.value.slice(0, 1));
const todayText = computed(() => {
  const now = new Date();
  const weekdays = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"];
  return `${now.getMonth() + 1} 月 ${now.getDate()} 日 · ${weekdays[now.getDay()]}`;
});
const pendingCount = computed(() => reservations.value.filter((item) => item.auditStatus === 0).length);
const approvedCount = computed(() => reservations.value.filter((item) => item.auditStatus === 1).length);
const latestReservation = computed(() => reservations.value[0] || null);

const statusLabels: Record<number, string> = { 0: "待审核", 1: "已通过", 2: "已驳回", 3: "已取消" };
const statusClasses: Record<number, string> = { 0: "pending", 1: "approved", 2: "rejected", 3: "cancelled" };
function statusLabel(status: number) { return statusLabels[status] || "未知"; }
function statusClass(status: number) { return statusClasses[status] || "cancelled"; }

async function load() {
  loading.value = true;
  loadError.value = false;
  try {
    const [labList, myList] = await Promise.all([api.getLabs(), api.getMyReservations()]);
    labs.value = labList;
    reservations.value = myList;
  } catch {
    loadError.value = true;
  } finally {
    loading.value = false;
  }
}

function openLab(id: number) {
  router.push(`/labs/${id}`);
}

onMounted(load);
</script>

<template>
  <div class="home-page">
    <header class="home-head">
      <div>
        <p class="eyebrow">{{ todayText }}</p>
        <h1>你好，{{ displayName }}</h1>
        <p class="sub">选一间实验室，把接下来的时间安排好。</p>
      </div>
      <span class="head-avatar">{{ avatarText }}</span>
    </header>

    <section class="hero-card">
      <div class="hero-orb"></div>
      <p class="hero-kicker">MY LABFLOW · STUDENT</p>
      <h2>下一间实验室，<br />就在这里。</h2>
      <p class="hero-desc">查看机房信息和逐小时空闲日历，挑一个没有冲突的时段提交预约。</p>
      <div class="hero-chips"><span>实时空闲日历</span><span>固定课程避开</span><span>在线审核进度</span></div>
    </section>

    <section class="quick-stats">
      <div class="stat-tile"><span class="stat-num">{{ labs.length }}</span><small>可用机房</small><em>间</em></div>
      <button class="stat-tile clickable" type="button" @click="router.push('/reservations')"><span class="stat-num amber">{{ pendingCount }}</span><small>待审核</small><em>条</em></button>
      <button class="stat-tile clickable" type="button" @click="router.push('/reservations')"><span class="stat-num purple">{{ approvedCount }}</span><small>已通过</small><em>条</em></button>
    </section>

    <section class="section-head">
      <div><h3>选择机房</h3><p>点击机房卡片查看 7 天内的空闲时段</p></div>
      <span class="section-tag">{{ labs.length }} 间开放中</span>
    </section>

    <div v-if="loading" class="loading-box"><van-loading size="19px" color="#16794b">正在读取机房信息...</van-loading></div>
    <div v-else-if="loadError" class="loading-box"><van-empty image="error" description="暂时无法读取机房，请检查后端或下拉刷新" /><van-button size="small" type="primary" round @click="load">重新加载</van-button></div>
    <div v-else-if="labs.length === 0" class="loading-box"><van-empty description="暂时没有开放的机房" /></div>

    <button v-for="lab in labs" v-else :key="lab.id" type="button" class="lab-card" @click="openLab(lab.id)">
      <span class="lab-icon"><van-icon name="cluster-o" /></span>
      <span class="lab-main">
        <strong>{{ lab.labName }}</strong>
        <small>{{ lab.remark || "标准实验室机房" }}</small>
        <span class="lab-meta"><em><van-icon name="friends-o" /> 可容纳 {{ lab.capacity }} 人</em><em><van-icon name="clock-o" /> {{ lab.openStart }}–{{ lab.openEnd }}</em></span>
      </span>
      <van-icon class="lab-arrow" name="arrow" />
    </button>

    <section v-if="latestReservation" class="latest-section">
      <div class="section-head"><div><h3>最近一笔预约</h3><p>最近提交的一条申请</p></div><button class="more-link" type="button" @click="router.push('/reservations')">全部预约 <van-icon name="arrow" /></button></div>
      <button type="button" class="latest-card" @click="router.push('/reservations')">
        <span class="latest-date"><b>{{ latestReservation.reserveDate.slice(8, 10) }}</b><small>{{ latestReservation.reserveDate.slice(5, 7) }} 月</small></span>
        <span class="latest-main"><strong>{{ latestReservation.labName }}</strong><small>{{ latestReservation.startTime }}–{{ latestReservation.endTime }} · {{ latestReservation.peopleNum }} 人</small></span>
        <span class="status-pill" :class="statusClass(latestReservation.auditStatus)">{{ statusLabel(latestReservation.auditStatus) }}</span>
      </button>
    </section>
  </div>
</template>

<style scoped>
.home-page { padding: 25px 17px 12px; }
.home-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding: 3px 3px 18px; }
.eyebrow { margin: 0 0 7px; color: #2a8a60; font-size: 9px; font-weight: 700; letter-spacing: 0.9px; }
.home-head h1 { margin: 0; color: #1a3224; font-size: 25px; font-weight: 700; letter-spacing: -0.6px; }
.sub { margin: 7px 0 0; color: #819288; font-size: 12px; }
.head-avatar { display: grid; place-items: center; width: 40px; height: 40px; margin-top: 3px; flex: none; border-radius: 14px; color: #16794b; background: #def5e8; font-size: 17px; font-weight: 700; }
.hero-card { position: relative; overflow: hidden; padding: 22px 19px 19px; border-radius: 20px; color: #fff; background: radial-gradient(circle at 92% 4%, rgba(155, 242, 190, 0.29), transparent 30%), linear-gradient(135deg, #104c33 0%, #16794b 55%, #1c8559 100%); box-shadow: 0 13px 28px rgba(18, 86, 53, 0.18); }
.hero-orb { position: absolute; right: -45px; bottom: -75px; width: 180px; height: 180px; border: 1px solid rgba(209, 255, 227, 0.15); border-radius: 50%; box-shadow: 0 0 0 28px rgba(255, 255, 255, 0.026), 0 0 0 57px rgba(255, 255, 255, 0.019); }
.hero-kicker { position: relative; z-index: 1; margin: 0 0 13px; color: #a8e7c0; font-size: 8px; font-weight: 700; letter-spacing: 1.8px; }
.hero-card h2 { position: relative; z-index: 1; margin: 0; font-size: 24px; line-height: 1.42; font-weight: 650; letter-spacing: -0.2px; }
.hero-desc { position: relative; z-index: 1; max-width: 290px; margin: 11px 0 16px; color: rgba(235, 255, 243, 0.72); font-size: 11px; line-height: 1.75; }
.hero-chips { position: relative; z-index: 1; display: flex; flex-wrap: wrap; gap: 6px; }
.hero-chips span { padding: 4px 7px; border: 1px solid rgba(205, 249, 222, 0.18); border-radius: 6px; color: #c2f0d5; font-size: 9px; background: rgba(255, 255, 255, 0.055); }
.quick-stats { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 9px; margin-top: 12px; }
.stat-tile { position: relative; display: flex; flex-direction: column; align-items: flex-start; padding: 11px 11px 10px; border: 1px solid #e2ece5; border-radius: 13px; background: #fff; text-align: left; }
.stat-tile.clickable { cursor: pointer; }
.stat-num { color: #1a764e; font-size: 22px; line-height: 1.25; font-weight: 700; letter-spacing: -0.6px; }
.stat-num.amber { color: #b17b24; }
.stat-num.purple { color: #735fa7; }
.stat-tile small { margin-top: 2px; color: #83948a; font-size: 10px; }
.stat-tile em { position: absolute; top: 16px; right: 10px; color: #a1afa7; font-size: 9px; font-style: normal; }
.section-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 11px; margin: 22px 3px 11px; }
.section-head h3 { margin: 0; color: #213a2a; font-size: 15px; font-weight: 650; }
.section-head p { margin: 4px 0 0; color: #92a298; font-size: 10px; }
.section-tag { flex: none; padding: 4px 8px; border-radius: 6px; color: #16794b; background: #e8f6ee; font-size: 9px; font-weight: 600; }
.loading-box { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 25px 10px; border: 1px solid #e2ece5; border-radius: 16px; background: #fff; text-align: center; }
.loading-box :deep(.van-empty) { padding: 8px 0; }
.loading-box :deep(.van-empty__description) { color: #83948a; font-size: 11px; }
.lab-card { display: flex; align-items: center; gap: 11px; width: 100%; margin-bottom: 10px; padding: 14px 12px 13px; border: 1px solid #e1ece4; border-radius: 16px; background: #fff; text-align: left; cursor: pointer; box-shadow: 0 3px 13px rgba(26, 75, 46, 0.035); }
.lab-icon { display: grid; place-items: center; width: 43px; height: 43px; flex: none; border-radius: 13px; color: #16794b; background: #e8f6ee; font-size: 22px; }
.lab-main { display: flex; flex: 1; flex-direction: column; min-width: 0; }
.lab-main strong { color: #263e2f; font-size: 13px; font-weight: 650; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.lab-main small { margin-top: 4px; color: #93a298; font-size: 10px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.lab-meta { display: flex; flex-wrap: wrap; gap: 5px 12px; margin-top: 7px; color: #6c8978; font-size: 10px; }
.lab-meta em { display: inline-flex; align-items: center; gap: 3px; font-style: normal; }
.lab-meta :deep(.van-icon) { font-size: 12px; color: #8eb49d; }
.lab-arrow { flex: none; color: #a2b5a8; font-size: 14px; }
.latest-section { margin-top: 8px; }
.more-link { display: inline-flex; align-items: center; gap: 2px; padding: 0; border: none; background: transparent; color: #24885d; font-size: 10px; cursor: pointer; }
.more-link :deep(.van-icon) { font-size: 11px; }
.latest-card { display: flex; align-items: center; gap: 11px; width: 100%; padding: 12px 13px; border: 1px solid #e2ece5; border-radius: 14px; background: #fff; text-align: left; cursor: pointer; }
.latest-date { display: flex; align-items: center; justify-content: center; flex-direction: column; width: 39px; height: 42px; flex: none; border-radius: 10px; color: #20835a; background: #eaf7ef; }
.latest-date b { font-size: 16px; line-height: 1.15; font-weight: 700; }
.latest-date small { margin-top: 1px; font-size: 8px; }
.latest-main { display: flex; flex: 1; flex-direction: column; min-width: 0; }
.latest-main strong { color: #2e4837; font-size: 12px; font-weight: 600; }
.latest-main small { margin-top: 4px; color: #8da097; font-size: 10px; }
.status-pill { flex: none; padding: 3px 7px; border-radius: 999px; font-size: 9px; font-weight: 600; }
.status-pill.pending { color: #9e6e1e; background: #fcf2df; }
.status-pill.approved { color: #16794b; background: #e6f6ed; }
.status-pill.rejected { color: #bd5e55; background: #fcecea; }
.status-pill.cancelled { color: #88988e; background: #eff3f0; }
</style>