<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { showConfirmDialog, showSuccessToast } from "vant";
import { api } from "@/api";
import type { Reservation } from "@/api/types";

const router = useRouter();
const rows = ref<Reservation[]>([]);
const loading = ref(true);
const cancellingId = ref<number | null>(null);
const activeFilter = ref<number | "all">("all");

const filters: { value: number | "all"; label: string }[] = [
  { value: "all", label: "全部" },
  { value: 0, label: "待审核" },
  { value: 1, label: "已通过" },
  { value: 2, label: "已驳回" },
  { value: 3, label: "已取消" },
];

const filteredRows = computed(() =>
  activeFilter.value === "all"
    ? rows.value
    : rows.value.filter((item) => item.auditStatus === activeFilter.value),
);

const statusMap: Record<number, { label: string; className: string }> = {
  0: { label: "待审核", className: "pending" },
  1: { label: "已通过", className: "approved" },
  2: { label: "已驳回", className: "rejected" },
  3: { label: "已取消", className: "cancelled" },
};
function statusMeta(status: number) {
  return statusMap[status] || { label: "未知", className: "cancelled" };
}
function countFor(value: number | "all") {
  return value === "all" ? rows.value.length : rows.value.filter((item) => item.auditStatus === value).length;
}

async function load() {
  loading.value = true;
  try {
    rows.value = await api.getMyReservations();
  } catch {
    // 错误提示由拦截器统一显示
  } finally {
    loading.value = false;
  }
}

async function cancelBooking(row: Reservation) {
  try {
    await showConfirmDialog({
      title: "取消预约",
      message: `确定取消「${row.labName}」${row.reserveDate} ${row.startTime}–${row.endTime} 的预约吗？取消后需重新提交。`,
      confirmButtonText: "确认取消",
      cancelButtonText: "再想想",
      confirmButtonColor: "#d05c52",
    });
  } catch {
    return;
  }
  cancellingId.value = row.id;
  try {
    await api.cancelReservation(row.id);
    showSuccessToast("预约已取消");
    await load();
  } catch {
    // 已审核/已取消等 409 错误由拦截器提示
  } finally {
    cancellingId.value = null;
  }
}

onMounted(load);
</script>

<template>
  <div class="bookings-page">
    <header class="h5-head">
      <div><p class="eyebrow">MY BOOKINGS</p><h1>我的预约</h1><p class="sub">查看申请进度，管理待审核预约。</p></div>
      <button class="refresh-btn" type="button" :disabled="loading" @click="load"><van-icon name="replay" /></button>
    </header>

    <div class="filter-strip">
      <button
        v-for="item in filters"
        :key="item.value"
        type="button"
        class="filter-chip"
        :class="{ active: activeFilter === item.value }"
        @click="activeFilter = item.value"
      >
        {{ item.label }}<span>{{ countFor(item.value) }}</span>
      </button>
    </div>

    <div v-if="loading" class="loading-box"><van-loading size="19px" color="#16794b">正在读取预约记录...</van-loading></div>

    <div v-else-if="filteredRows.length === 0" class="empty-card">
      <van-empty description="这里还没有预约记录" :image-size="78" />
      <p>没有符合条件的记录，去首页挑一间机房看看空闲时段吧。</p>
      <van-button round size="small" type="primary" @click="router.push('/home')">去预约机房</van-button>
    </div>

    <template v-else>
      <article v-for="row in filteredRows" :key="row.id" class="booking-card" :class="'st-' + statusMeta(row.auditStatus).className">
        <div class="card-top">
          <div class="date-box"><b>{{ row.reserveDate.slice(8, 10) }}</b><small>{{ row.reserveDate.slice(5, 7) }} 月</small></div>
          <div class="card-main">
            <h3>{{ row.labName }}</h3>
            <p>{{ row.startTime }}–{{ row.endTime }} <i>·</i> {{ row.peopleNum }} 人</p>
          </div>
          <span class="status-pill" :class="statusMeta(row.auditStatus).className">{{ statusMeta(row.auditStatus).label }}</span>
        </div>

        <div class="purpose-row"><van-icon name="notes-o" /><span>{{ row.purpose }}</span></div>

        <div v-if="row.auditStatus === 2" class="reject-box"><strong>驳回原因</strong><span>{{ row.auditMsg || "管理员未填写原因" }}</span></div>
        <div v-if="row.auditStatus === 1" class="info-line">审核通过时间：{{ row.auditTime || "-" }}</div>
        <div v-if="row.auditStatus === 3" class="info-line">取消时间：{{ row.auditTime || "-" }}</div>

        <div class="card-foot">
          <small>预约编号 #{{ row.id }} · 提交于 {{ row.createTime }}</small>
          <van-button
            v-if="row.auditStatus === 0"
            size="small"
            round
            plain
            type="danger"
            :loading="cancellingId === row.id"
            @click="cancelBooking(row)"
          >
            取消预约
          </van-button>
        </div>
      </article>
    </template>
  </div>
</template>

<style scoped>
.bookings-page { padding: 25px 17px 13px; }
.h5-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; padding: 3px 3px 18px; }
.eyebrow { margin: 0 0 6px; color: #21865a; font-size: 9px; font-weight: 700; letter-spacing: 1.8px; }
.h5-head h1 { margin: 0; color: #1a3224; font-size: 25px; font-weight: 700; letter-spacing: -0.6px; }
.sub { margin: 7px 0 0; color: #819288; font-size: 12px; }
.refresh-btn { display: grid; place-items: center; width: 34px; height: 34px; margin-top: 7px; flex: none; border: 1px solid #dce9e0; border-radius: 11px; color: #3a7e5a; background: #fff; font-size: 16px; cursor: pointer; }
.refresh-btn:disabled { opacity: 0.55; }
.filter-strip { display: flex; gap: 7px; margin-bottom: 14px; overflow-x: auto; padding: 1px 1px 4px; scrollbar-width: none; }
.filter-strip::-webkit-scrollbar { display: none; }
.filter-chip { display: inline-flex; align-items: center; gap: 4px; flex: 0 0 auto; padding: 7px 10px; border: 1px solid #e1ece4; border-radius: 999px; background: #fff; color: #7c9284; font-size: 10px; cursor: pointer; }
.filter-chip span { display: inline-block; min-width: 14px; padding: 1px 3px; border-radius: 999px; background: #eff5f0; color: #7b9181; text-align: center; font-size: 9px; }
.filter-chip.active { border-color: #16794b; background: #16794b; color: #fff; font-weight: 600; box-shadow: 0 5px 12px rgba(22, 121, 75, 0.16); }
.filter-chip.active span { background: rgba(255, 255, 255, 0.19); color: #e2fff0; }
.loading-box { display: flex; justify-content: center; padding: 43px 10px; border: 1px solid #e2ece5; border-radius: 16px; background: #fff; }
.empty-card { padding: 17px 17px 23px; border: 1px solid #e2ece5; border-radius: 17px; background: #fff; text-align: center; }
.empty-card :deep(.van-empty) { padding: 8px 0 8px; }
.empty-card :deep(.van-empty__description) { color: #82948a; font-size: 12px; }
.empty-card p { max-width: 270px; margin: 0 auto 15px; color: #94a59a; font-size: 11px; line-height: 1.7; }
.booking-card { position: relative; overflow: hidden; padding: 15px 14px 12px; margin-bottom: 11px; border: 1px solid #e1ece4; border-radius: 17px; background: #fff; box-shadow: 0 4px 17px rgba(26, 75, 46, 0.04); }
.booking-card.st-pending { border-left: 3px solid #e4ac4a; }
.booking-card.st-approved { border-left: 3px solid #2aa971; }
.booking-card.st-rejected { border-left: 3px solid #d97469; }
.booking-card.st-cancelled { border-left: 3px solid #a6b2aa; }
.card-top { display: flex; align-items: center; gap: 10px; }
.date-box { display: flex; align-items: center; flex-direction: column; width: 43px; height: 46px; flex: none; padding-top: 5px; border-radius: 11px; color: #16794b; background: #eaf7ef; }
.date-box b { font-size: 18px; line-height: 1.1; font-weight: 700; }
.date-box small { margin-top: 2px; color: #6f9c83; font-size: 8px; }
.card-main { flex: 1; min-width: 0; }
.card-main h3 { margin: 0; overflow: hidden; color: #2a4233; font-size: 13px; font-weight: 650; text-overflow: ellipsis; white-space: nowrap; }
.card-main p { margin: 6px 0 0; color: #658271; font-size: 11px; font-family: "Consolas", "Menlo", monospace; }
.card-main p i { margin: 0 3px; color: #a9b9ae; font-style: normal; }
.status-pill { flex: none; padding: 4px 8px; border-radius: 999px; font-size: 9px; font-weight: 600; }
.status-pill.pending { color: #9c6b1d; background: #fcf2de; }
.status-pill.approved { color: #16794b; background: #e5f6ec; }
.status-pill.rejected { color: #b75a50; background: #fcebe9; }
.status-pill.cancelled { color: #7d9083; background: #eef3ef; }
.purpose-row { display: flex; align-items: flex-start; gap: 5px; margin-top: 12px; color: #536d5d; font-size: 11px; line-height: 1.65; }
.purpose-row :deep(.van-icon) { margin-top: 2px; color: #8ba795; font-size: 13px; }
.reject-box { display: flex; flex-direction: column; gap: 3px; margin-top: 10px; padding: 8px 10px; border-radius: 9px; color: #ac5d54; background: #fef2f0; font-size: 10px; line-height: 1.65; }
.reject-box strong { font-size: 10px; font-weight: 650; }
.info-line { margin-top: 9px; color: #91a299; font-size: 10px; }
.card-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: 13px; padding-top: 10px; border-top: 1px solid #edf3ee; }
.card-foot small { color: #a0aea6; font-size: 9px; }
.card-foot :deep(.van-button) { height: 27px; padding: 0 11px; font-size: 10px; }
</style>