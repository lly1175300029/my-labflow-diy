<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { Check, Download, Refresh, Search, View } from "@element-plus/icons-vue";
import { api } from "@/api";
import type { Lab, Reservation, ReservationQuery } from "@/api/types";

type StatusTagType = "warning" | "success" | "danger" | "info";

const rows = ref<Reservation[]>([]);
const labs = ref<Lab[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const loading = ref(false);
const exporting = ref(false);

const filters = reactive<{ labId: number | ""; date: string; auditStatus: number | "" }>({
  labId: "",
  date: "",
  auditStatus: "",
});

const detailVisible = ref(false);
const detailRow = ref<Reservation | null>(null);

const rejectVisible = ref(false);
const rejectTarget = ref<Reservation | null>(null);
const rejectReason = ref("");
const rejecting = ref(false);

function statusMeta(status: number): { label: string; type: StatusTagType } {
  switch (status) {
    case 0:
      return { label: "待审核", type: "warning" };
    case 1:
      return { label: "已通过", type: "success" };
    case 2:
      return { label: "已驳回", type: "danger" };
    case 3:
      return { label: "已取消", type: "info" };
    default:
      return { label: "未知", type: "info" };
  }
}

function buildFilterParams(): Omit<ReservationQuery, "pageNum" | "pageSize"> {
  const params: Omit<ReservationQuery, "pageNum" | "pageSize"> = {};
  if (filters.labId !== "") params.labId = filters.labId;
  if (filters.date) params.date = filters.date;
  if (filters.auditStatus !== "") params.auditStatus = filters.auditStatus;
  return params;
}

async function loadLabs() {
  try {
    labs.value = await api.getLabs();
  } catch {
    // 拦截器已提示
  }
}

async function load() {
  loading.value = true;
  try {
    const data = await api.getReservations({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...buildFilterParams(),
    });
    rows.value = data.records;
    total.value = data.total;
  } catch {
    // 错误提示由拦截器统一显示
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  pageNum.value = 1;
  load();
}

function resetFilters() {
  filters.labId = "";
  filters.date = "";
  filters.auditStatus = "";
  pageNum.value = 1;
  load();
}

function handlePageChange(page: number) {
  pageNum.value = page;
  load();
}

function handleSizeChange(size: number) {
  pageSize.value = size;
  pageNum.value = 1;
  load();
}

function openDetail(row: Reservation) {
  detailRow.value = row;
  detailVisible.value = true;
}

async function approve(row: Reservation) {
  try {
    await ElMessageBox.confirm(
      `通过预约 #${row.id}（${row.labName}，${row.reserveDate} ${row.startTime}–${row.endTime}）吗？通过后该时段将被占用。`,
      "审核通过",
      { type: "success", confirmButtonText: "确认通过", cancelButtonText: "取消" },
    );
  } catch {
    return;
  }
  try {
    await api.auditReservation({ id: row.id, auditStatus: 1 });
    ElMessage.success("该预约已通过审核");
    await load();
  } catch {
    // 409 与已通过预约冲突等由拦截器显示；记录保持待审核
  }
}

function openReject(row: Reservation) {
  rejectTarget.value = row;
  rejectReason.value = "";
  rejectVisible.value = true;
}

async function submitReject() {
  if (!rejectTarget.value) return;
  const reason = rejectReason.value.trim();
  if (!reason) {
    ElMessage.warning("驳回预约时必须填写驳回原因");
    return;
  }
  rejecting.value = true;
  try {
    await api.auditReservation({ id: rejectTarget.value.id, auditStatus: 2, auditMsg: reason });
    ElMessage.success("该预约已驳回");
    rejectVisible.value = false;
    await load();
  } catch {
    // 错误提示由拦截器统一显示
  } finally {
    rejecting.value = false;
  }
}

async function exportExcel() {
  exporting.value = true;
  try {
    const blob = await api.downloadReservations(buildFilterParams());
    const url = URL.createObjectURL(blob);
    const now = new Date();
    const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, "0")}${String(now.getDate()).padStart(2, "0")}`;
    const link = document.createElement("a");
    link.href = url;
    link.download = `预约记录_${stamp}.xlsx`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    ElMessage.success("Excel 已生成，请查看浏览器下载");
  } catch {
    ElMessage.error("导出失败，请确认后端服务正常");
  } finally {
    exporting.value = false;
  }
}

onMounted(async () => {
  await Promise.all([loadLabs(), load()]);
});
</script>

<template>
  <div class="reservations-page">
    <section class="page-head">
      <div>
        <p class="eyebrow">RESERVATIONS</p>
        <h1>预约管理</h1>
        <p class="desc">集中查看并审核学生提交的机房预约。待审核记录可通过或驳回；通过前后端会再次检查是否与固定课和其他已通过预约冲突。</p>
      </div>
      <el-button type="primary" plain :icon="Download" :loading="exporting" @click="exportExcel">导出 Excel</el-button>
    </section>

    <section class="filter-card">
      <div class="filter-item">
        <label>机房</label>
        <el-select v-model="filters.labId" placeholder="全部机房" style="width: 215px">
          <el-option label="全部机房" value="" />
          <el-option v-for="lab in labs" :key="lab.id" :label="lab.labName" :value="lab.id" />
        </el-select>
      </div>
      <div class="filter-item">
        <label>预约日期</label>
        <el-date-picker
          v-model="filters.date"
          type="date"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          placeholder="全部日期"
          clearable
          style="width: 162px"
        />
      </div>
      <div class="filter-item">
        <label>审核状态</label>
        <el-select v-model="filters.auditStatus" placeholder="全部状态" style="width: 142px">
          <el-option label="全部状态" value="" />
          <el-option label="待审核" :value="0" />
          <el-option label="已通过" :value="1" />
          <el-option label="已驳回" :value="2" />
          <el-option label="已取消" :value="3" />
        </el-select>
      </div>
      <div class="filter-actions">
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
      </div>
    </section>

    <section class="table-wrap">
      <div class="table-top">
        <span>共 <b>{{ total }}</b> 条预约记录</span>
        <span class="table-hint">导出将使用当前筛选条件；审核状态仅“待审核”可操作</span>
      </div>
      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column label="预约内容" min-width="230">
          <template #default="{ row }">
            <div class="reservation-title"><span class="id-chip">#{{ row.id }}</span><span class="purpose">{{ row.purpose }}</span></div>
            <div class="muted">提交于 {{ row.createTime }}</div>
          </template>
        </el-table-column>
        <el-table-column label="申请人" width="150">
          <template #default="{ row }">
            <div class="user-cell"><span class="avatar">{{ String(row.realName || row.username || "?").slice(0, 1) }}</span><div><div class="strong">{{ row.realName }}</div><div class="muted">@{{ row.username }}</div></div></div>
          </template>
        </el-table-column>
        <el-table-column label="机房" min-width="175">
          <template #default="{ row }"><span class="lab-name">{{ row.labName }}</span></template>
        </el-table-column>
        <el-table-column label="预约时段" width="182">
          <template #default="{ row }">
            <div class="date-text">{{ row.reserveDate }}</div>
            <div class="time-pill">{{ row.startTime }} <i>–</i> {{ row.endTime }}</div>
          </template>
        </el-table-column>
        <el-table-column label="人数" width="74" align="center">
          <template #default="{ row }"><span class="people">{{ row.peopleNum }}<small>人</small></span></template>
        </el-table-column>
        <el-table-column label="状态" width="105">
          <template #default="{ row }"><el-tag :type="statusMeta(row.auditStatus).type" size="small" round>{{ statusMeta(row.auditStatus).label }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="222" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="openDetail(row)">详情</el-button>
            <template v-if="row.auditStatus === 0">
              <el-button link type="success" :icon="Check" @click="approve(row)">通过</el-button>
              <el-button link type="danger" @click="openReject(row)">驳回</el-button>
            </template>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的预约记录" :image-size="78" /></template>
      </el-table>
      <div class="pagination-row">
        <el-pagination
          :current-page="pageNum"
          :page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </section>

    <el-dialog v-model="detailVisible" title="预约详情" width="640px" destroy-on-close>
      <template v-if="detailRow">
        <div class="detail-head">
          <div><span class="id-chip">#{{ detailRow.id }}</span><strong>{{ detailRow.purpose }}</strong></div>
          <el-tag :type="statusMeta(detailRow.auditStatus).type" round>{{ statusMeta(detailRow.auditStatus).label }}</el-tag>
        </div>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="机房">{{ detailRow.labName }}</el-descriptions-item>
          <el-descriptions-item label="预约人数">{{ detailRow.peopleNum }} 人</el-descriptions-item>
          <el-descriptions-item label="预约日期">{{ detailRow.reserveDate }}</el-descriptions-item>
          <el-descriptions-item label="预约时段">{{ detailRow.startTime }} – {{ detailRow.endTime }}</el-descriptions-item>
          <el-descriptions-item label="申请人">{{ detailRow.realName }}（@{{ detailRow.username }}）</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ detailRow.createTime }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ detailRow.auditTime || "尚未审核" }}</el-descriptions-item>
          <el-descriptions-item label="审核意见">{{ detailRow.auditMsg || "—" }}</el-descriptions-item>
        </el-descriptions>
      </template>
      <template #footer><el-button type="primary" @click="detailVisible = false">知道了</el-button></template>
    </el-dialog>

    <el-dialog v-model="rejectVisible" title="驳回预约" width="500px" destroy-on-close>
      <template v-if="rejectTarget">
        <p class="reject-tip">预约 #{{ rejectTarget.id }} · {{ rejectTarget.realName }} · {{ rejectTarget.labName }} {{ rejectTarget.reserveDate }} {{ rejectTarget.startTime }}–{{ rejectTarget.endTime }}</p>
        <el-form label-position="top" @submit.prevent>
          <el-form-item label="驳回原因（必填）" required>
            <el-input v-model="rejectReason" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="例如：请补充实验设备需求，或改约其他空闲时段" />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejecting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.reservations-page { padding: 30px 36px 40px; min-height: 100%; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 21px; }
.eyebrow { margin: 0 0 8px; color: #1d8757; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
h1 { margin: 0; color: #18291f; font-size: 27px; line-height: 1.35; font-weight: 700; letter-spacing: -0.5px; }
.desc { max-width: 770px; margin: 9px 0 0; color: #7d8d83; font-size: 13px; line-height: 1.7; }
.filter-card { display: flex; flex-wrap: wrap; align-items: flex-end; gap: 14px 17px; padding: 16px 18px; margin-bottom: 15px; background: #fff; border: 1px solid var(--lab-border); border-radius: 14px; box-shadow: 0 4px 18px rgba(20, 69, 45, 0.04); }
.filter-item { display: flex; flex-direction: column; gap: 6px; }
.filter-item label { color: #7d8f83; font-size: 11px; font-weight: 600; }
.filter-actions { display: flex; gap: 8px; margin-left: auto; }
.table-wrap { overflow: hidden; background: #fff; border: 1px solid var(--lab-border); border-radius: 15px; box-shadow: var(--lab-shadow); }
.table-top { display: flex; justify-content: space-between; align-items: center; gap: 15px; padding: 15px 18px 13px; color: #809086; font-size: 11px; border-bottom: 1px solid #eef4ef; }
.table-top b { color: #16794b; font-size: 15px; font-weight: 650; }
.table-hint { color: #a1afa7; }
.table-wrap :deep(.el-table) { --el-table-header-bg-color: #f6faf7; --el-table-row-hover-bg-color: #f7fbf8; --el-table-border-color: #edf3ee; --el-table-text-color: #3f5246; --el-table-header-text-color: #7d8e82; font-size: 12px; }
.table-wrap :deep(th.el-table__cell) { height: 43px; font-size: 11px; font-weight: 600; }
.table-wrap :deep(td.el-table__cell) { padding: 11px 0; }
.table-wrap :deep(.cell) { padding: 0 14px; }
.reservation-title { display: flex; align-items: center; gap: 7px; min-width: 0; }
.id-chip { display: inline-flex; align-items: center; padding: 2px 6px; border-radius: 5px; color: #537061; background: #edf5ef; font-size: 10px; font-weight: 600; font-family: "Consolas", monospace; white-space: nowrap; }
.purpose { color: #2c4435; font-size: 12px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.muted { margin-top: 4px; color: #98a69e; font-size: 10px; }
.user-cell { display: flex; align-items: center; gap: 9px; }
.avatar { display: grid; place-items: center; width: 29px; height: 29px; flex: none; border-radius: 9px; color: #2a7653; background: #e8f5ed; font-size: 11px; font-weight: 650; }
.strong { color: #2c4435; font-size: 12px; font-weight: 600; }
.lab-name { color: #385744; font-size: 12px; }
.date-text { color: #3b5545; font-size: 11px; font-weight: 600; margin-bottom: 4px; }
.time-pill { display: inline-flex; align-items: center; gap: 5px; color: #507461; font-size: 10px; font-family: "Consolas", monospace; }
.time-pill i { color: #afbcb4; font-style: normal; }
.people { color: #2f4c39; font-size: 13px; font-weight: 650; }
.people small { margin-left: 2px; color: #98a69e; font-size: 10px; font-weight: 400; }
.pagination-row { display: flex; justify-content: flex-end; padding: 16px 18px; }
.pagination-row :deep(.el-pagination) { --el-color-primary: #16794b; font-size: 12px; }
.detail-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; margin-bottom: 17px; padding-bottom: 15px; border-bottom: 1px solid #eaf1ec; }
.detail-head > div { display: flex; align-items: center; gap: 8px; color: #2c4435; font-size: 14px; }
.reject-tip { margin: 0 0 17px; padding: 10px 12px; border-radius: 8px; background: #fbf5ec; color: #85662e; font-size: 11px; line-height: 1.7; }
@media (max-width: 1260px) { .reservations-page { padding-left: 24px; padding-right: 24px; } .table-hint { display: none; } }
</style>