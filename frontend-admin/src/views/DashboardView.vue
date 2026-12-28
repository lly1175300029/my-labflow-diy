<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from "vue";
import { Calendar, CircleCheck, Clock, OfficeBuilding, Refresh } from "@element-plus/icons-vue";
import * as echarts from "echarts";
import { api } from "@/api";
import type { DashboardStat } from "@/api/types";
import { auth } from "@/stores/auth";

const stat = ref<DashboardStat | null>(null);
const loading = ref(true);
const updatedAt = ref("--");
const trendEl = ref<HTMLDivElement>();
const statusEl = ref<HTMLDivElement>();
let trendChart: ReturnType<typeof echarts.init> | null = null;
let statusChart: ReturnType<typeof echarts.init> | null = null;

const statusColors = ["#e1a23a", "#16794b", "#db6a5f", "#9fada5"];

const greeting = computed(() => {
  const hour = new Date().getHours();
  if (hour < 6) return "夜深了";
  if (hour < 12) return "上午好";
  if (hour < 18) return "下午好";
  return "晚上好";
});

const totalReservations = computed(
  () => stat.value?.statusDistribution.reduce((sum, item) => sum + item.count, 0) ?? 0,
);

const statCards = computed(() => {
  const data = stat.value;
  return [
    {
      key: "labs", label: "机房总数", value: data?.labTotal ?? "--", unit: "间",
      hint: `启用中 ${data?.enabledLabCount ?? "--"} 间`, badge: "LABS", tone: "green", icon: OfficeBuilding,
    },
    {
      key: "today", label: "今日新增", value: data?.todayNew ?? "--", unit: "条",
      hint: "按预约提交时间统计", badge: "TODAY", tone: "blue", icon: Calendar,
    },
    {
      key: "pending", label: "待审核", value: data?.pendingCount ?? "--", unit: "条",
      hint: "等待管理员处理", badge: "PENDING", tone: "amber", icon: Clock,
    },
    {
      key: "approved", label: "已通过", value: data?.approvedCount ?? "--", unit: "条",
      hint: "当前有效的预约占用", badge: "APPROVED", tone: "purple", icon: CircleCheck,
    },
  ];
});

async function load() {
  loading.value = true;
  try {
    stat.value = await api.getDashboardStat();
    updatedAt.value = new Date().toLocaleTimeString("zh-CN", { hour12: false });
  } catch {
    // 错误提示由 axios 拦截器统一显示
  } finally {
    loading.value = false;
  }
  await nextTick();
  renderCharts();
}

function renderCharts() {
  if (!stat.value) return;

  if (trendEl.value) {
    if (!trendChart) trendChart = echarts.init(trendEl.value);
    trendChart.setOption({
      animationDuration: 700,
      tooltip: {
        trigger: "axis",
        backgroundColor: "#163f2d",
        borderWidth: 0,
        textStyle: { color: "#fff", fontSize: 12 },
      },
      grid: { left: 8, right: 18, top: 24, bottom: 4, containLabel: true },
      xAxis: {
        type: "category",
        boundaryGap: false,
        data: stat.value.trend.map((item) => item.date),
        axisLine: { lineStyle: { color: "#e2ece5" } },
        axisTick: { show: false },
        axisLabel: { color: "#8c9d92", fontSize: 11, margin: 13 },
      },
      yAxis: {
        type: "value",
        minInterval: 1,
        splitLine: { lineStyle: { color: "#edf3ee", type: "dashed" } },
        axisLabel: { color: "#8c9d92", fontSize: 11 },
      },
      series: [
        {
          name: "新增预约",
          type: "line",
          smooth: 0.35,
          symbol: "circle",
          symbolSize: 8,
          data: stat.value.trend.map((item) => item.count),
          lineStyle: { color: "#16794b", width: 3 },
          itemStyle: { color: "#16794b", borderColor: "#fff", borderWidth: 2 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: "rgba(47, 191, 122, 0.26)" },
              { offset: 1, color: "rgba(47, 191, 122, 0.01)" },
            ]),
          },
        },
      ],
    });
  }

  if (statusEl.value) {
    if (!statusChart) statusChart = echarts.init(statusEl.value);
    statusChart.setOption({
      animationDuration: 700,
      tooltip: {
        trigger: "item",
        backgroundColor: "#163f2d",
        borderWidth: 0,
        textStyle: { color: "#fff", fontSize: 12 },
        formatter: "{b}：{c} 条（{d}%）",
      },
      series: [
        {
          type: "pie",
          radius: ["66%", "86%"],
          center: ["50%", "50%"],
          avoidLabelOverlap: true,
          padAngle: 2,
          itemStyle: { borderRadius: 7, borderColor: "#fff", borderWidth: 2 },
          label: { show: false },
          labelLine: { show: false },
          data: stat.value.statusDistribution.map((item, index) => ({
            name: item.label,
            value: item.count,
            itemStyle: { color: statusColors[index] },
          })),
        },
      ],
    });
  }
}

function resizeCharts() {
  trendChart?.resize();
  statusChart?.resize();
}

onMounted(async () => {
  window.addEventListener("resize", resizeCharts);
  await load();
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", resizeCharts);
  trendChart?.dispose();
  statusChart?.dispose();
  trendChart = null;
  statusChart = null;
});
</script>

<template>
  <div
    v-loading="loading"
    class="dashboard-page"
    element-loading-text="正在读取运营数据..."
    element-loading-background="rgba(243, 247, 244, 0.72)"
  >
    <template v-if="stat">
      <section class="hero-row">
        <div>
          <p class="eyebrow">OVERVIEW</p>
          <h1>{{ greeting }}，{{ auth.user?.realName || "管理员" }} <span class="hello-mark">✦</span></h1>
          <p class="hero-desc">这里是 My LabFlow 的实时运营概况。先看整体，再决定今天先处理哪一批预约。</p>
        </div>
        <div class="hero-actions">
          <span class="updated">数据更新于 {{ updatedAt }}</span>
          <el-button class="refresh-button" :icon="Refresh" :loading="loading" @click="load">刷新数据</el-button>
        </div>
      </section>

      <section class="stat-grid">
        <article v-for="card in statCards" :key="card.key" class="page-card stat-card" :class="card.tone">
          <div class="stat-top">
            <span class="stat-icon"><el-icon><component :is="card.icon" /></el-icon></span>
            <span class="stat-badge">{{ card.badge }}</span>
          </div>
          <p class="stat-label">{{ card.label }}</p>
          <div class="stat-value">{{ card.value }}<small>{{ card.unit }}</small></div>
          <p class="stat-hint">{{ card.hint }}</p>
        </article>
      </section>

      <section class="chart-grid">
        <article class="page-card chart-card trend-card">
          <header class="card-head">
            <div>
              <h2>近 7 天预约新增趋势</h2>
              <p>按预约提交时间统计，每天的新申请数量</p>
            </div>
            <span class="soft-tag">最近 7 天</span>
          </header>
          <div ref="trendEl" class="trend-chart"></div>
        </article>

        <article class="page-card chart-card status-card">
          <header class="card-head">
            <div>
              <h2>预约状态分布</h2>
              <p>当前所有预约的状态构成</p>
            </div>
          </header>
          <div class="status-body">
            <div class="donut-wrap">
              <div ref="statusEl" class="donut-chart"></div>
              <div class="donut-center">
                <strong>{{ totalReservations }}</strong>
                <span>预约总数</span>
              </div>
            </div>
            <ul class="status-legend">
              <li v-for="(item, index) in stat.statusDistribution" :key="item.status">
                <i :style="{ background: statusColors[index] }"></i>
                <span>{{ item.label }}</span>
                <b>{{ item.count }}</b>
              </li>
            </ul>
          </div>
        </article>
      </section>

      <p class="source-note">数据来源：<code>GET /api/reservation/stat</code> · 后端 Redis 缓存 60 秒，预约写操作会主动失效</p>
    </template>
  </div>
</template>

<style scoped>
.dashboard-page { padding: 30px 36px 36px; min-height: 100%; }
.hero-row { display: flex; justify-content: space-between; align-items: flex-end; gap: 24px; margin-bottom: 25px; }
.eyebrow { margin: 0 0 8px; color: #1d8757; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
.hero-row h1 { margin: 0; font-size: 28px; line-height: 1.3; font-weight: 700; letter-spacing: -0.5px; color: #18291f; }
.hello-mark { display: inline-block; margin-left: 4px; color: #e8b34a; font-size: 20px; vertical-align: 2px; }
.hero-desc { margin: 10px 0 0; color: #7c8c82; font-size: 13px; line-height: 1.7; }
.hero-actions { display: flex; align-items: center; gap: 15px; padding-bottom: 4px; flex: none; }
.updated { color: #98a69e; font-size: 11px; }
.refresh-button { border-radius: 9px; border-color: #d7e6dc; color: #2a5940; background: #fff; }
.refresh-button:hover { background: #f0f8f3; border-color: #a4cbb5; color: #16794b; }
.stat-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 18px; margin-bottom: 20px; }
.stat-card { --tone: #16794b; --tone-soft: #e8f6ee; position: relative; padding: 19px 21px 18px; overflow: hidden; transition: transform 0.18s ease, box-shadow 0.18s ease; }
.stat-card:hover { transform: translateY(-2px); box-shadow: 0 12px 30px rgba(20, 69, 45, 0.1); }
.stat-card::after { content: ""; position: absolute; width: 92px; height: 92px; right: -37px; top: -39px; border-radius: 50%; background: var(--tone-soft); opacity: 0.8; }
.stat-card.blue { --tone: #3e80b8; --tone-soft: #eaf3fb; }
.stat-card.amber { --tone: #b78027; --tone-soft: #fcf3e4; }
.stat-card.purple { --tone: #7765ad; --tone-soft: #f0edf9; }
.stat-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; position: relative; z-index: 1; }
.stat-icon { display: grid; place-items: center; width: 36px; height: 36px; border-radius: 11px; color: var(--tone); background: var(--tone-soft); font-size: 19px; }
.stat-badge { color: var(--tone); font-size: 9px; font-weight: 700; letter-spacing: 1.5px; opacity: 0.72; }
.stat-label { margin: 0; color: #7a8b80; font-size: 12px; }
.stat-value { margin-top: 3px; color: #192b20; font-size: 34px; line-height: 1.28; font-weight: 700; letter-spacing: -1px; }
.stat-value small { margin-left: 5px; color: #87968c; font-size: 12px; font-weight: 400; letter-spacing: 0; }
.stat-hint { margin: 6px 0 0; color: #98a59e; font-size: 11px; }
.chart-grid { display: grid; grid-template-columns: minmax(0, 1.58fr) minmax(330px, 0.9fr); gap: 20px; margin-bottom: 20px; }
.chart-card { padding: 21px 23px 13px; min-width: 0; }
.card-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 15px; margin-bottom: 4px; }
.card-head h2 { margin: 0; font-size: 15px; font-weight: 650; color: #22362a; }
.card-head p { margin: 6px 0 0; color: #96a39c; font-size: 11px; }
.trend-chart { width: 100%; height: 286px; margin-top: 7px; }
.status-body { display: flex; flex-direction: column; align-items: center; padding-top: 2px; }
.donut-wrap { position: relative; width: 212px; height: 212px; }
.donut-chart { width: 100%; height: 100%; }
.donut-center { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; pointer-events: none; }
.donut-center strong { color: #1e3526; font-size: 29px; line-height: 1.2; letter-spacing: -1px; }
.donut-center span { margin-top: 2px; color: #94a299; font-size: 11px; }
.status-legend { width: 100%; display: grid; grid-template-columns: 1fr 1fr; gap: 9px 22px; margin: 3px 0 0; padding: 0 4px; list-style: none; }
.status-legend li { display: flex; align-items: center; gap: 7px; color: #738379; font-size: 11px; }
.status-legend i { width: 7px; height: 7px; border-radius: 50%; flex: none; }
.status-legend span { flex: 1; }
.status-legend b { color: #2d4636; font-size: 13px; font-weight: 650; }
.source-note { margin: 17px 2px 0; color: #9aa9a0; font-size: 10px; }
.source-note code { padding: 2px 5px; border-radius: 4px; background: #eaf2ec; color: #527560; font-family: "Consolas", monospace; font-size: 10px; }
</style>