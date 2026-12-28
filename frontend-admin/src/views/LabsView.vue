<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from "element-plus";
import { Delete, Edit, OfficeBuilding, Plus, Refresh, Search } from "@element-plus/icons-vue";
import { api } from "@/api";
import type { Lab, LabPayload } from "@/api/types";

const labs = ref<Lab[]>([]);
const loading = ref(false);
const keyword = ref("");
const statusFilter = ref<number | "">("");

const enabledCount = computed(() => labs.value.filter((item) => item.status === 1).length);
const filteredLabs = computed(() => {
  const word = keyword.value.trim().toLowerCase();
  return labs.value.filter((item) => {
    const matchWord = !word || item.labName.toLowerCase().includes(word) || (item.remark || "").toLowerCase().includes(word);
    const matchStatus = statusFilter.value === "" || item.status === statusFilter.value;
    return matchWord && matchStatus;
  });
});

const dialogVisible = ref(false);
const saving = ref(false);
const editingId = ref<number | null>(null);
const formRef = ref<FormInstance>();
const form = reactive<LabPayload>({
  labName: "",
  capacity: 40,
  openStart: "08:00",
  openEnd: "21:00",
  status: 1,
  remark: "",
});
const rules: FormRules = {
  labName: [{ required: true, message: "请输入机房名称", trigger: "blur" }],
  capacity: [{ required: true, message: "请输入最大容纳人数", trigger: "change" }],
  openStart: [{ required: true, message: "请选择开放开始时间", trigger: "change" }],
  openEnd: [{ required: true, message: "请选择开放结束时间", trigger: "change" }],
};
const dialogTitle = computed(() => (editingId.value ? "编辑机房" : "新增机房"));

function resetForm() {
  editingId.value = null;
  Object.assign(form, { labName: "", capacity: 40, openStart: "08:00", openEnd: "21:00", status: 1, remark: "" });
}

async function load() {
  loading.value = true;
  try {
    labs.value = await api.getLabs();
  } catch {
    // 错误提示由请求拦截器统一显示
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  resetForm();
  dialogVisible.value = true;
}

function openEdit(row: Lab) {
  resetForm();
  editingId.value = row.id;
  Object.assign(form, {
    labName: row.labName,
    capacity: row.capacity,
    openStart: row.openStart,
    openEnd: row.openEnd,
    status: row.status,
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
  if (form.openEnd <= form.openStart) {
    ElMessage.warning("开放结束时间必须晚于开始时间");
    return;
  }
  saving.value = true;
  try {
    const payload: LabPayload = {
      ...form,
      labName: form.labName.trim(),
      remark: form.remark.trim(),
      ...(editingId.value ? { id: editingId.value } : {}),
    };
    if (editingId.value) {
      await api.updateLab(payload);
      ElMessage.success("机房信息已更新");
    } else {
      await api.addLab(payload);
      ElMessage.success("机房已新增");
    }
    dialogVisible.value = false;
    await load();
  } catch {
    // 409 等错误由拦截器提示
  } finally {
    saving.value = false;
  }
}

async function toggleStatus(row: Lab, value: string | number | boolean) {
  try {
    const updated = await api.updateLabStatus({ id: row.id, status: value === true ? 1 : 0 });
    row.status = updated.status;
    ElMessage.success(`已${updated.status === 1 ? "启用" : "禁用"}「${row.labName}」`);
  } catch {
    // 失败时行内状态不变
  }
}

async function removeLab(row: Lab) {
  try {
    await ElMessageBox.confirm(
      `确定删除机房「${row.labName}」吗？有预约记录的机房会被系统拒绝删除，可改为禁用。`,
      "删除机房",
      { type: "warning", confirmButtonText: "确认删除", cancelButtonText: "取消" },
    );
  } catch {
    return;
  }
  try {
    await api.deleteLab(row.id);
    ElMessage.success("机房已删除");
    await load();
  } catch {
    // 409 等错误由拦截器提示
  }
}

onMounted(load);
</script>

<template>
  <div class="labs-page">
    <section class="page-head">
      <div>
        <p class="eyebrow">LABORATORIES</p>
        <h1>机房管理</h1>
        <p class="desc">维护实验室的基本信息、开放时间与启用状态。禁用后学生端不再可见，也不能提交新预约。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增机房</el-button>
    </section>

    <section class="summary-strip">
      <div><span class="sum-icon green"><el-icon><OfficeBuilding /></el-icon></span><div><small>机房总数</small><strong>{{ labs.length }}<em>间</em></strong></div></div>
      <div><span class="sum-icon teal"><el-icon><OfficeBuilding /></el-icon></span><div><small>当前启用</small><strong>{{ enabledCount }}<em>间</em></strong></div></div>
    </section>

    <section class="toolbar">
      <div class="toolbar-left">
        <el-input v-model="keyword" :prefix-icon="Search" placeholder="搜索机房名称或备注" clearable style="width: 248px" />
        <el-select v-model="statusFilter" placeholder="全部状态" style="width: 132px">
          <el-option label="全部状态" value="" />
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <span class="count-hint">显示 {{ filteredLabs.length }} / {{ labs.length }} 间</span>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </section>

    <section class="table-wrap">
      <el-table v-loading="loading" :data="filteredLabs" row-key="id">
        <el-table-column label="机房" min-width="270">
          <template #default="{ row }">
            <div class="lab-cell">
              <span class="lab-avatar"><el-icon><OfficeBuilding /></el-icon></span>
              <div class="lab-text">
                <div class="strong">{{ row.labName }}</div>
                <div class="muted">编号 #{{ row.id }} · {{ row.remark || "暂无备注" }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="容量" width="105">
          <template #default="{ row }"><span class="cap">{{ row.capacity }} <small>人</small></span></template>
        </el-table-column>
        <el-table-column label="开放时间" width="180">
          <template #default="{ row }"><span class="time-pill">{{ row.openStart }} <i>–</i> {{ row.openEnd }}</span></template>
        </el-table-column>
        <el-table-column label="启用状态" width="150">
          <template #default="{ row }">
            <div class="status-cell">
              <el-switch :model-value="row.status === 1" @change="(value: string | number | boolean) => toggleStatus(row, value)" />
              <span :class="row.status === 1 ? 'is-on' : 'is-off'">{{ row.status === 1 ? "启用" : "禁用" }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="removeLab(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的机房" :image-size="78" /></template>
      </el-table>
    </section>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="570px" destroy-on-close @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="机房名称" prop="labName">
          <el-input v-model="form.labName" maxlength="100" show-word-limit placeholder="例如：计科 203" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="最大容纳人数" prop="capacity">
            <el-input-number v-model="form.capacity" :min="1" :max="5000" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="启用状态">
            <el-radio-group v-model="form.status">
              <el-radio-button :value="1">启用</el-radio-button>
              <el-radio-button :value="0">禁用</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
        <div class="form-row">
          <el-form-item label="每日开放开始" prop="openStart">
            <el-time-picker v-model="form.openStart" format="HH:mm" value-format="HH:mm" :clearable="false" style="width: 100%" />
          </el-form-item>
          <el-form-item label="每日开放结束" prop="openEnd">
            <el-time-picker v-model="form.openEnd" format="HH:mm" value-format="HH:mm" :clearable="false" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="例如：高性能图形工作站，适合算法实验" />
        </el-form-item>
        <p class="form-tip">开放时间会约束预约时段；有历史预约的机房只能禁用、不能删除。</p>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? "保存修改" : "确认新增" }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.labs-page { padding: 30px 36px 40px; min-height: 100%; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 22px; }
.eyebrow { margin: 0 0 8px; color: #1d8757; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
h1 { margin: 0; color: #18291f; font-size: 27px; line-height: 1.35; font-weight: 700; letter-spacing: -0.5px; }
.desc { margin: 9px 0 0; color: #7d8d83; font-size: 13px; line-height: 1.7; }
.summary-strip { display: flex; gap: 14px; margin-bottom: 16px; }
.summary-strip > div { flex: 1; display: flex; align-items: center; gap: 11px; padding: 13px 16px; background: #fff; border: 1px solid var(--lab-border); border-radius: 13px; }
.sum-icon { display: grid; place-items: center; width: 35px; height: 35px; border-radius: 10px; font-size: 17px; flex: none; }
.sum-icon.green { color: #16794b; background: #e9f7ef; }
.sum-icon.teal { color: #2f8794; background: #e9f5f7; }
.summary-strip small { display: block; margin-bottom: 1px; color: #8b9b91; font-size: 11px; }
.summary-strip strong { color: #21392b; font-size: 20px; font-weight: 650; line-height: 1.3; }
.summary-strip em { margin-left: 4px; color: #94a299; font-size: 11px; font-style: normal; font-weight: 400; }
.toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 14px 17px; margin-bottom: 15px; background: #fff; border: 1px solid var(--lab-border); border-radius: 13px; box-shadow: 0 4px 18px rgba(20, 69, 45, 0.04); }
.toolbar-left { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.count-hint { color: #8b9a90; font-size: 11px; }
.table-wrap { overflow: hidden; background: #fff; border: 1px solid var(--lab-border); border-radius: 15px; box-shadow: var(--lab-shadow); }
.table-wrap :deep(.el-table) { --el-table-header-bg-color: #f6faf7; --el-table-row-hover-bg-color: #f7fbf8; --el-table-border-color: #edf3ee; --el-table-text-color: #3f5246; --el-table-header-text-color: #7d8e82; font-size: 12px; }
.table-wrap :deep(th.el-table__cell) { height: 46px; font-size: 11px; font-weight: 600; }
.table-wrap :deep(td.el-table__cell) { padding: 11px 0; }
.table-wrap :deep(.cell) { padding: 0 15px; }
.lab-cell { display: flex; align-items: center; gap: 11px; min-width: 0; }
.lab-avatar { display: grid; place-items: center; width: 34px; height: 34px; flex: none; border-radius: 10px; background: #eef8f2; color: #16794b; font-size: 17px; }
.lab-text { min-width: 0; }
.strong { color: #233c2c; font-size: 12px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.muted { margin-top: 3px; color: #94a299; font-size: 10px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cap { color: #2c4938; font-size: 15px; font-weight: 650; }
.cap small { margin-left: 2px; color: #95a39b; font-size: 10px; font-weight: 400; }
.time-pill { display: inline-flex; align-items: center; gap: 6px; padding: 4px 9px; border-radius: 7px; background: #f2f7f4; color: #426650; font-size: 11px; font-family: "Consolas", "Menlo", monospace; }
.time-pill i { color: #a7b6ac; font-style: normal; }
.status-cell { display: flex; align-items: center; gap: 8px; font-size: 11px; }
.is-on { color: #16794b; }
.is-off { color: #9aa7a0; }
.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.form-tip { margin: 0 0 3px; padding: 9px 11px; border-radius: 8px; background: #f4faf6; color: #7d9483; font-size: 11px; line-height: 1.6; }
@media (max-width: 1260px) { .labs-page { padding-left: 26px; padding-right: 26px; } }
</style>