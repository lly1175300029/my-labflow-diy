<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage, type FormInstance, type FormRules } from "element-plus";
import { Edit, Key, Plus, Refresh, Search, User as UserIcon } from "@element-plus/icons-vue";
import { api } from "@/api";
import type { UserAddPayload, UserInfo, UserQuery, UserUpdatePayload } from "@/api/types";
import { auth } from "@/stores/auth";

const rows = ref<UserInfo[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const loading = ref(false);
const filters = reactive<{ keyword: string; role: number | ""; status: number | "" }>({
  keyword: "",
  role: "",
  status: "",
});

function roleMeta(role: number): { label: string; type: "warning" | "success" | "info" | "danger" } {
  return role === 1
    ? { label: "管理员", type: "warning" }
    : { label: "学生", type: "info" };
}
function statusLabel(status: number) {
  return status === 1 ? "启用" : "禁用";
}

async function load() {
  loading.value = true;
  try {
    const params: UserQuery = { pageNum: pageNum.value, pageSize: pageSize.value };
    const word = filters.keyword.trim();
    if (word) params.keyword = word;
    if (filters.role !== "") params.role = filters.role;
    if (filters.status !== "") params.status = filters.status;
    const data = await api.getUsers(params);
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
  filters.keyword = "";
  filters.role = "";
  filters.status = "";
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

/* ---------- 新增学生账号 ---------- */
const addVisible = ref(false);
const addSaving = ref(false);
const addFormRef = ref<FormInstance>();
const addForm = reactive<UserAddPayload>({ username: "", password: "", realName: "" });
const addRules: FormRules = {
  username: [
    { required: true, message: "请输入登录账号", trigger: "blur" },
    { pattern: /^[a-zA-Z0-9_]{4,30}$/, message: "账号需为 4–30 位字母、数字或下划线", trigger: "blur" },
  ],
  password: [
    { required: true, message: "请输入初始密码", trigger: "blur" },
    { min: 6, max: 32, message: "初始密码长度需为 6–32 位", trigger: "blur" },
  ],
  realName: [
    { required: true, message: "请输入学生姓名", trigger: "blur" },
    { max: 50, message: "姓名不能超过 50 个字符", trigger: "blur" },
  ],
};

function openAdd() {
  Object.assign(addForm, { username: "", password: "", realName: "" });
  addVisible.value = true;
}

async function submitAdd() {
  try {
    await addFormRef.value?.validate();
  } catch {
    return;
  }
  addSaving.value = true;
  try {
    await api.addUser({
      username: addForm.username.trim(),
      password: addForm.password,
      realName: addForm.realName.trim(),
    });
    ElMessage.success("学生账号已新增，可使用该账号登录 H5");
    addVisible.value = false;
    pageNum.value = 1;
    await load();
  } catch {
    // 409 账号已存在等由拦截器提示
  } finally {
    addSaving.value = false;
  }
}

/* ---------- 编辑姓名/状态 ---------- */
const editVisible = ref(false);
const editSaving = ref(false);
const editFormRef = ref<FormInstance>();
const editForm = reactive<UserUpdatePayload>({ id: 0, realName: "", status: 1 });
const editUsername = ref("");
const editRules: FormRules = {
  realName: [
    { required: true, message: "请输入姓名", trigger: "blur" },
    { max: 50, message: "姓名不能超过 50 个字符", trigger: "blur" },
  ],
};

function openEdit(row: UserInfo) {
  Object.assign(editForm, { id: row.id, realName: row.realName, status: row.status });
  editUsername.value = row.username;
  editVisible.value = true;
}

async function submitEdit() {
  try {
    await editFormRef.value?.validate();
  } catch {
    return;
  }
  editSaving.value = true;
  try {
    await api.updateUser({
      id: editForm.id,
      realName: editForm.realName.trim(),
      status: editForm.status,
    });
    ElMessage.success("用户信息已更新");
    editVisible.value = false;
    await load();
  } catch {
    // 400 不能禁用自己/最后管理员 由拦截器提示
  } finally {
    editSaving.value = false;
  }
}

/* ---------- 重置密码 ---------- */
const resetVisible = ref(false);
const resetSaving = ref(false);
const resetFormRef = ref<FormInstance>();
const resetTarget = ref<UserInfo | null>(null);
const resetForm = reactive({ id: 0, newPassword: "", confirmPassword: "" });
const resetRules: FormRules = {
  newPassword: [
    { required: true, message: "请输入新密码", trigger: "blur" },
    { min: 6, max: 32, message: "新密码长度需为 6–32 位", trigger: "blur" },
  ],
  confirmPassword: [{ required: true, message: "请再次输入新密码", trigger: "blur" }],
};

function openReset(row: UserInfo) {
  resetTarget.value = row;
  Object.assign(resetForm, { id: row.id, newPassword: "", confirmPassword: "" });
  resetVisible.value = true;
}

async function submitReset() {
  try {
    await resetFormRef.value?.validate();
  } catch {
    return;
  }
  if (resetForm.newPassword !== resetForm.confirmPassword) {
    ElMessage.warning("两次输入的新密码不一致");
    return;
  }
  resetSaving.value = true;
  try {
    await api.resetUserPassword({ id: resetForm.id, newPassword: resetForm.newPassword });
    ElMessage.success(`已重置 ${resetTarget.value?.realName || ""} 的登录密码`);
    resetVisible.value = false;
  } catch {
    // 错误提示由拦截器统一显示
  } finally {
    resetSaving.value = false;
  }
}

onMounted(load);
</script>

<template>
  <div class="users-page">
    <section class="page-head">
      <div>
        <p class="eyebrow">PEOPLE &amp; ACCESS</p>
        <h1>用户管理</h1>
        <p class="desc">维护学生和教师账号。管理员在 PC 后台管理账号；学生使用账号密码登录移动端 H5，通过后即可预约机房。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openAdd">新增学生</el-button>
    </section>

    <section class="filter-card">
      <div class="filter-item grow">
        <label>关键字</label>
        <el-input v-model="filters.keyword" :prefix-icon="Search" placeholder="搜索账号或真实姓名" clearable style="width: 250px" @keyup.enter="handleSearch" />
      </div>
      <div class="filter-item">
        <label>角色</label>
        <el-select v-model="filters.role" placeholder="全部角色" style="width: 132px">
          <el-option label="全部角色" value="" />
          <el-option label="管理员" :value="1" />
          <el-option label="学生" :value="0" />
        </el-select>
      </div>
      <div class="filter-item">
        <label>账号状态</label>
        <el-select v-model="filters.status" placeholder="全部状态" style="width: 132px">
          <el-option label="全部状态" value="" />
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </div>
      <div class="filter-actions">
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="resetFilters">重置</el-button>
      </div>
    </section>

    <section class="table-wrap">
      <div class="table-top"><span>共 <b>{{ total }}</b> 个账号</span><span class="table-hint">管理员账号建议保留至少一名启用中的账号；不能被删除，只能禁用或重置密码</span></div>
      <el-table v-loading="loading" :data="rows" row-key="id">
        <el-table-column label="用户" min-width="260">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="avatar"><el-icon><UserIcon /></el-icon></span>
              <div>
                <div class="strong">{{ row.realName }} <span v-if="row.id === auth.user?.id" class="me-chip">当前账号</span></div>
                <div class="muted">@{{ row.username }} · ID #{{ row.id }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="112">
          <template #default="{ row }"><el-tag :type="roleMeta(row.role).type" size="small" round>{{ roleMeta(row.role).label }}</el-tag></template>
        </el-table-column>
        <el-table-column label="状态" width="105">
          <template #default="{ row }"><span class="status-dot" :class="row.status === 1 ? 'on' : 'off'"><i></i>{{ statusLabel(row.status) }}</span></template>
        </el-table-column>
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }"><span class="time-text">{{ row.createTime }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="188" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" :icon="Key" @click="openReset(row)">重置密码</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的账号" :image-size="78" /></template>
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

    <el-dialog v-model="addVisible" title="新增学生账号" width="500px" destroy-on-close>
      <el-form ref="addFormRef" :model="addForm" :rules="addRules" label-position="top">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="addForm.username" maxlength="30" placeholder="4–30 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="初始密码" prop="password">
          <el-input v-model="addForm.password" type="password" show-password maxlength="32" placeholder="6–32 位，建议包含字母和数字" />
        </el-form-item>
        <el-form-item label="学生姓名" prop="realName">
          <el-input v-model="addForm.realName" maxlength="50" placeholder="请输入真实姓名" />
        </el-form-item>
        <p class="form-tip">新账号固定为“学生”角色、启用状态。请把初始密码告知学生，可稍后在列表中重置密码。</p>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="addSaving" @click="submitAdd">确认新增</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="编辑用户" width="500px" destroy-on-close>
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-position="top">
        <div class="locked-field"><span>登录账号</span><strong>@{{ editUsername }}</strong><small>登录账号与角色不可在这里修改</small></div>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="editForm.realName" maxlength="50" />
        </el-form-item>
        <el-form-item label="账号状态">
          <el-radio-group v-model="editForm.status">
            <el-radio-button :value="1">启用</el-radio-button>
            <el-radio-button :value="0">禁用</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <p class="form-tip">禁用后该账号无法登录，也不能预约；不能禁用当前登录账号，也不能禁用最后一名启用中的管理员。</p>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="submitEdit">保存修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置登录密码" width="480px" destroy-on-close>
      <p class="reset-tip">正在为 <strong>{{ resetTarget?.realName }}</strong>（@{{ resetTarget?.username }}）重置密码。重置后旧密码立即失效。</p>
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-position="top">
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="resetForm.newPassword" type="password" show-password maxlength="32" placeholder="6–32 位新密码" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="resetForm.confirmPassword" type="password" show-password maxlength="32" placeholder="请再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="warning" :loading="resetSaving" @click="submitReset">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.users-page { padding: 30px 36px 40px; min-height: 100%; }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 21px; }
.eyebrow { margin: 0 0 8px; color: #1d8757; font-size: 10px; font-weight: 700; letter-spacing: 2px; }
h1 { margin: 0; color: #18291f; font-size: 27px; line-height: 1.35; font-weight: 700; letter-spacing: -0.5px; }
.desc { max-width: 760px; margin: 9px 0 0; color: #7d8d83; font-size: 13px; line-height: 1.7; }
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
.user-cell { display: flex; align-items: center; gap: 11px; }
.avatar { display: grid; place-items: center; width: 34px; height: 34px; flex: none; border-radius: 10px; color: #16794b; background: #eaf6ef; font-size: 16px; }
.strong { color: #2b4334; font-size: 12px; font-weight: 600; }
.muted { margin-top: 3px; color: #96a49c; font-size: 10px; }
.me-chip { display: inline-block; margin-left: 5px; padding: 1px 6px; border-radius: 5px; color: #16794b; background: #e6f6ed; font-size: 9px; font-weight: 600; vertical-align: 1px; }
.status-dot { display: inline-flex; align-items: center; gap: 6px; font-size: 11px; }
.status-dot i { width: 6px; height: 6px; border-radius: 50%; }
.status-dot.on { color: #16794b; }
.status-dot.on i { background: #2ea56d; box-shadow: 0 0 0 3px rgba(46, 165, 109, 0.1); }
.status-dot.off { color: #9aa69f; }
.status-dot.off i { background: #b3beb7; }
.time-text { color: #70877a; font-size: 11px; font-family: "Consolas", "Menlo", monospace; }
.pagination-row { display: flex; justify-content: flex-end; padding: 16px 18px; }
.pagination-row :deep(.el-pagination) { --el-color-primary: #16794b; font-size: 12px; }
.form-tip { margin: 0 0 3px; padding: 9px 11px; border-radius: 8px; background: #f4faf6; color: #7d9483; font-size: 11px; line-height: 1.65; }
.locked-field { display: flex; align-items: center; gap: 8px; margin-bottom: 17px; padding: 10px 12px; border-radius: 8px; background: #f6f9f7; }
.locked-field span { color: #8b9c91; font-size: 11px; }
.locked-field strong { color: #2b4c39; font-size: 13px; }
.locked-field small { margin-left: auto; color: #a2b0a8; font-size: 10px; }
.reset-tip { margin: 0 0 17px; padding: 10px 12px; border-radius: 8px; background: #fdf7eb; color: #80652f; font-size: 11px; line-height: 1.7; }
@media (max-width: 1260px) { .users-page { padding-left: 24px; padding-right: 24px; } .table-hint { display: none; } }
</style>