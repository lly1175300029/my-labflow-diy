<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from "element-plus";
import { Calendar, Delete, Edit, Plus, Refresh } from "@element-plus/icons-vue";
import { api } from "@/api";
import type { FixedSchedule, FixedSchedulePayload, Lab } from "@/api/types";

const WEEKDAY_LABELS = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"];
function weekdayLabel(day: number) {
  return WEEKDAY_LABELS[day - 1] || "-";
}

const labs = ref<Lab[]>([]);
const rows = ref<FixedSchedule[]>([]);
const loading = ref(false);
const labFilter = ref<number | "">("");
const weekdayFilter = ref<number | "">("");

const filteredRows = computed(() =>
  rows.value.filter((row) => {
    const matchLab = labFilter.value === "" || row.labId === labFilter.value;
    const matchDay = weekdayFilter.value === "" || row.weekDay === weekdayFilter.value;
    return matchLab && matchDay;
  }),
);
const coveredLabs = computed(() => new Set(filteredRows.value.map((row) => row.labId)).size);

const dialogVisible = ref(false);
const saving = ref(false);
const editingId = ref<number | null>(null);
const formRef = ref<FormInstance>();
const form = reactive<FixedSchedulePayload>({
  labId: null,
  weekDay: 1,
  startTime: "08:00",
  endTime: "10:00",
  remark: "",
});
const rules: FormRules = {
  labId: [{ required: true, message: "请选择机房", trigger: "change" }],
  weekDay: [{ required: true, message: "请选择星期", trigger: "change" }],
  startTime: [{ required: true, message: "请选择开始时间", trigger: "change" }],
  endTime: [{ required: true, message: "请选择结束时间", trigger: "change" }],
};
const dialogTitle = computed(() => (editingId.value ? "编辑固定课程时段" : "新增固定课程时段"));

function resetForm() {
  editingId.value = null;
  Object.assign(form, {
    labId: labs.value[0]?.id ?? null,
    weekDay: 1,
    startTime: "08:00",
    endTime: "10:00",
    remark: "",
  });
}

async function load() {
  loading.value = true;
  try {
    const [labList, fixedList] = await Promise.all([api.getLabs(), api.getFixedSchedules()]);
    labs.value = labList;
    rows.value = fixedList;
  } catch {
    // 错误提示由拦截器显示
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  resetForm();
  dialogVisible.value = true;
}

function openEdit(row: FixedSchedule) {
  resetForm();
  editingId.value = row.id;
  Object.assign(form, {
    labId: row.labId,
    weekDay: row.weekDay,
    startTime: row.startTime,
    endTime: row.endTime,
    remark: row.remark || "",
  });
  dialogVisible.value = true;
}

async function submit() {
  try {
    await formRef.value?.validate();
  } catch {
    return;
  }
  if (form.labId === null) return;
  if (form.endTime <= form.startTime) {
    ElMessage.warning("占用结束时间必须晚于开始时间");
    return;
  }
  saving.value = true;
  try {
    const payload: FixedSchedulePayload = {
      ...form,
      labId: form.labId,
      remark: form.remark.trim(),
      ...(editingId.value ? { id: editingId.value } : {}),
    };
    if (editingId.value) {
      await api.updateFixedSchedule(payload);
      ElMessage.success("固定课程时段已更新");
    } else {
      await api.addFixedSchedule(payload);
      ElMessage.success("固定课程时段已新增");
    }
    dialogVisible.value = false;
    await load();
  } catch {
    // 409 冲突/400 超开放时间等由拦截器统一提示
  } finally {
    saving.value = false;
  }
}

async function removeRow(row: FixedSchedule) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.labName}」${weekdayLabel(row.weekDay)} ${row.startTime}–${row.endTime} 的固定占用吗？`,
      "删除固定时段",
      { type: "warning", confirmButtonText: "确认删除", cancelButtonText: "取消" },
    );
  } catch {
    return;
  }
  try {
    await api.deleteFixedSchedule(row.id);
    ElMessage.success("固定时段已删除");
    await load();
  } catch {
    // 错误提示由拦截器显示
  }
}

onMounted(load);
</script>

<template>
  <div class="fixed-page">
    <section class="page-head">
      <div>
        <p class="eyebrow">FIXED SCHEDULES</p>
        <h1>固定课程时段</h1>
        <p class="desc">配置每周重复的课程占用。固定课程优先级最高，学生无法预约与其重叠的时段。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增固定时段</el-button>
    </section>

    <div class="hint-banner">
      <span class="hint-icon"><el-icon><Calendar /></el-icon></span>
      <div>
        <strong>固定时段 ≠ 具体某一天的预约</strong>
        <p>一条固定时段代表“每周几的某个时间有课”，会每周重复。新增或修改时会检查是否在机房开放时间内、是否与同机房同星期的固定时段重叠、是否与未来已通过的预约冲突。</p>
      </div>
    </div>

    <section class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="labFilter" placeholder="全部机房" style="width: 220px">
          <el-option label="全部机房" value="" />
          <el-option v-for="lab in labs" :key="lab.id" :label="lab.labName + (lab.status === 0 ? '（已禁用）' : '')" :value="lab.id" />
        </el-select>
        <el-select v-model="weekdayFilter" placeholder="全部星期" style="width: 132px">
          <el-option label="全部星期" value="" />
          <el-option v-for="(label, index) in WEEKDAY_LABELS" :key="label" :label="label" :value="index + 1" />
        </el-select>
        <span class="count-hint">共 {{ filteredRows.length }} 条 · 覆盖 {{ coveredLabs }} 间机房</span>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </section>

    <section class="table-wrap">
      <el-table v-loading="loading" :data="filteredRows" row-key="id">
        <el-table-column label="机房" min-width="225">
          <template #default="{ row }">
            <div class="strong">{{ row.labName }}</div>
            <div class="muted">机房编号 #{{ row.labId }}</div>
          </template>
        </el-table-column>
        <el-table-column label="每周占用" width="112">
          <template #default="{ row }"><span class="week-chip" :class="'day-' + row.weekDay">{{ weekdayLabel(row.weekDay) }}</span></template>
        </el-table-column>
        <el-table-column label="时间段" width="185">
          <template #default="{ row }"><span class="time-pill">{{ row.startTime }} <i>–</i> {{ row.endTime }}</span></template>
        </el-table-column>
        <el-table-column label="课程 / 说明" min-width="220">
          <template #default="{ row }">
            <span v-if="row.remark" class="remark-text">{{ row.remark }}</span>
            <span v-else class="muted">未填写说明</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="removeRow(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有符合条件的固定课程时段" :image-size="78">
            <el-button type="primary" plain size="small" @click="openCreate">新增一条</el-button>
          </el-empty>
        </template>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="550px" destroy-on-close @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-row">
          <el-form-item label="机房" prop="labId">
            <el-select v-model="form.labId" placeholder="请选择机房" style="width: 100%">
              <el-option v-for="lab in labs" :key="lab.id" :label="lab.labName + (lab.status === 0 ? '（已禁用）' : '')" :value="lab.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="每周星期" prop="weekDay">
            <el-select v-model="form.weekDay" placeholder="请选择星期" style="width: 100%">
              <el-option v-for="(label, index) in WEEKDAY_LABELS" :key="label" :label="label" :value="index + 1" />
            </el-select>
          </el-form-item>
        </div>
        <div class="form-row">
          <el-form-item label="开始时间" prop="startTime">
            <el-time-picker v-model="form.startTime" format="HH:mm" value-format="HH:mm" :clearable="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="结束时间" prop="endTime">
            <el-time-picker v-model="form.endTime" format="HH:mm" value-format="HH:mm" :clearable="false" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="课程名称 / 说明">
          <el-input v-model="form.remark" maxlength="200" show-word-limit placeholder="例如：数据结构（固定课程）" />
        </el-form-item>
        <p class="form-tip">时段必须落在所选机房的每日开放时间内；同一机房、同一星期内不可与其他固定时段重叠。</p>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? "保存修改" : "确认新增" }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.fixed-page { padding: 30px 36px 40px; min-height: 100%; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 22px; }
.eyebrow { margin: 0 0 8px; color: #1d8757; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
h1 { margin: 0; color: #18291f; font-size: 27px; line-height: 1.35; font-weight: 700; letter-spacing: -0.5px; }
.desc { margin: 9px 0 0; color: #7d8d83; font-size: 13px; line-height: 1.7; }
.hint-banner { display: flex; align-items: flex-start; gap: 12px; margin-bottom: 15px; padding: 14px 17px; border: 1px solid #d7ede0; border-radius: 13px; background: linear-gradient(100deg, #f0faf4, #f8fcf9); }
.hint-icon { display: grid; place-items: center; width: 33px; height: 33px; flex: none; border-radius: 10px; color: #16794b; background: #dff4e8; font-size: 17px; }
.hint-banner strong { display: block; margin: 1px 0 4px; color: #28523a; font-size: 12px; font-weight: 650; }
.hint-banner p { margin: 0; color: #7a9483; font-size: 11px; line-height: 1.7; }
.toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 14px 17px; margin-bottom: 15px; background: #fff; border: 1px solid var(--lab-border); border-radius: 13px; box-shadow: 0 4px 18px rgba(20, 69, 45, 0.04); }
.toolbar-left { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.count-hint { color: #8b9a90; font-size: 11px; }
.table-wrap { overflow: hidden; background: #fff; border: 1px solid var(--lab-border); border-radius: 15px; box-shadow: var(--lab-shadow); }
.table-wrap :deep(.el-table) { --el-table-header-bg-color: #f6faf7; --el-table-row-hover-bg-color: #f7fbf8; --el-table-border-color: #edf3ee; --el-table-text-color: #3f5246; --el-table-header-text-color: #7d8e82; font-size: 12px; }
.table-wrap :deep(th.el-table__cell) { height: 46px; font-size: 11px; font-weight: 600; }
.table-wrap :deep(td.el-table__cell) { padding: 11px 0; }
.table-wrap :deep(.cell) { padding: 0 15px; }
.strong { color: #233c2c; font-size: 12px; font-weight: 600; }
.muted { margin-top: 3px; color: #94a299; font-size: 10px; }
.week-chip { display: inline-flex; align-items: center; justify-content: center; min-width: 54px; padding: 4px 10px; border-radius: 8px; color: #2e6548; background: #eaf7ef; font-size: 11px; font-weight: 600; }
.week-chip.day-6, .week-chip.day-7 { color: #896219; background: #fcf3e3; }
.time-pill { display: inline-flex; align-items: center; gap: 6px; padding: 4px 9px; border-radius: 7px; background: #f2f7f4; color: #426650; font-size: 11px; font-family: "Consolas", "Menlo", monospace; }
.time-pill i { color: #a7b6ac; font-style: normal; }
.remark-text { color: #385143; font-size: 12px; }
.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.form-tip { margin: 0 0 3px; padding: 9px 11px; border-radius: 8px; background: #f4faf6; color: #7d9483; font-size: 11px; line-height: 1.6; }
@media (max-width: 1260px) { .fixed-page { padding-left: 26px; padding-right: 26px; } }
</style>