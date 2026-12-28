<script setup lang="ts">
import { reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ArrowRight, Lock, User } from "@element-plus/icons-vue";
import { ElMessage, type FormInstance, type FormRules } from "element-plus";
import { api } from "@/api";
import { setAuth } from "@/stores/auth";

const router = useRouter();
const route = useRoute();
const formRef = ref<FormInstance>();
const loading = ref(false);
const form = reactive({
  username: "liluyao",
  password: "2024211717",
});
const rules: FormRules = {
  username: [{ required: true, message: "请输入登录账号", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
};

function fillDemo() {
  form.username = "liluyao";
  form.password = "2024211717";
  ElMessage.success("已填入演示管理员账号");
}

async function submit() {
  try {
    await formRef.value?.validate();
  } catch {
    return;
  }
  loading.value = true;
  try {
    const result = await api.login({ ...form });
    if (result.user.role !== 1) {
      ElMessage.error("该账号不是管理员，无法进入 PC 管理后台");
      return;
    }
    setAuth(result);
    ElMessage.success(`欢迎回来，${result.user.realName}`);
    const redirect = typeof route.query.redirect === "string" ? route.query.redirect : "/dashboard";
    await router.replace(redirect);
  } catch {
    // 错误提示由 axios 拦截器统一显示
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-page">
    <section class="brand-panel">
      <span class="orb orb-one"></span>
      <span class="orb orb-two"></span>
      <div class="brand-top">
        <span class="brand-mark">ML</span>
        <div>
          <div class="brand-name">My LabFlow</div>
          <div class="brand-sub">LAB RESERVATION SYSTEM</div>
        </div>
      </div>

      <div class="hero-copy">
        <p class="eyebrow">FROM ZERO TO FULL STACK</p>
        <h1>让每一次<br />实验室预约，<br /><span>都清清楚楚。</span></h1>
        <p class="lead">从数据库到接口，从 PC 后台到学生 H5，这个系统正在由我们一步一步写出来。</p>
        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-dot">01</span>
            <div><strong>固定课程优先</strong><p>课表占用先在日历中锁定，学生只能选择真正空闲的时段。</p></div>
          </div>
          <div class="feature-item">
            <span class="feature-dot">02</span>
            <div><strong>审核流程可追溯</strong><p>待审核、已通过、已驳回、已取消，每一次流转都有记录。</p></div>
          </div>
          <div class="feature-item">
            <span class="feature-dot">03</span>
            <div><strong>前后端真正联调</strong><p>Vue 3 + Element Plus + ECharts，数据来自我们自己的 Spring Boot。</p></div>
          </div>
        </div>
      </div>

      <div class="brand-foot">
        <span>Vue 3</span><i></i><span>Spring Boot 3</span><i></i><span>MySQL 8</span><i></i><span>Redis 7.2</span>
      </div>
    </section>

    <section class="form-panel">
      <div class="login-card">
        <div class="login-badge">管理员入口</div>
        <h2>欢迎回来</h2>
        <p class="login-desc">登录后进入 PC 管理后台，查看实验室运营概况。</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" :prefix-icon="User" placeholder="请输入管理员账号" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" :prefix-icon="Lock" type="password" show-password placeholder="请输入密码" autocomplete="current-password" />
          </el-form-item>
          <el-button class="login-button" type="primary" :loading="loading" @click="submit">
            {{ loading ? "正在登录..." : "进入管理后台" }}
            <el-icon v-if="!loading" class="button-arrow"><ArrowRight /></el-icon>
          </el-button>
        </el-form>

        <button class="demo-account" type="button" @click="fillDemo">
          <span class="demo-icon">D</span>
          <span class="demo-text"><strong>演示管理员账号</strong><em>liluyao&nbsp;&nbsp;/&nbsp;&nbsp;2024211717</em></span>
          <span class="demo-action">一键填入</span>
        </button>
        <p class="login-note">仅管理员账号可登录后台；学生请使用移动端 H5。</p>
      </div>
      <p class="copyright">My LabFlow · 从零构建的实验室预约管理系统</p>
    </section>
  </div>
</template>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: minmax(560px, 1.1fr) minmax(480px, 0.9fr); background: #f5f8f5; }
.brand-panel { position: relative; overflow: hidden; display: flex; flex-direction: column; justify-content: space-between; padding: 44px 64px 34px; color: #fff; background: radial-gradient(circle at 90% 8%, rgba(131, 236, 177, 0.28), transparent 32%), linear-gradient(146deg, #0e5c39 0%, #16794b 46%, #145f40 100%); }
.orb { position: absolute; border-radius: 50%; pointer-events: none; }
.orb-one { width: 440px; height: 440px; right: -190px; top: 170px; border: 1px solid rgba(255, 255, 255, 0.15); box-shadow: 0 0 0 48px rgba(255, 255, 255, 0.028), 0 0 0 98px rgba(255, 255, 255, 0.02); }
.orb-two { width: 200px; height: 200px; right: 100px; bottom: 65px; background: rgba(183, 247, 210, 0.09); }
.brand-top { display: flex; align-items: center; gap: 13px; position: relative; z-index: 1; }
.brand-mark { width: 46px; height: 46px; display: grid; place-items: center; border-radius: 14px; background: #e7faee; color: #12633e; font-weight: 800; font-size: 16px; letter-spacing: -1px; box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12); }
.brand-name { font-size: 20px; font-weight: 700; letter-spacing: 0.2px; }
.brand-sub { margin-top: 3px; font-size: 9px; letter-spacing: 2.6px; color: rgba(233, 255, 242, 0.62); }
.hero-copy { position: relative; z-index: 1; max-width: 570px; padding: 28px 0 34px; }
.eyebrow { margin: 0 0 24px; font-size: 11px; letter-spacing: 3px; font-weight: 700; color: #aee9c9; }
.hero-copy h1 { margin: 0; font-size: clamp(42px, 4.2vw, 64px); line-height: 1.19; font-weight: 700; letter-spacing: -2px; }
.hero-copy h1 span { color: #b4f3cd; }
.lead { max-width: 500px; margin: 26px 0 34px; font-size: 14px; line-height: 1.9; color: rgba(240, 255, 246, 0.76); }
.feature-list { display: grid; gap: 18px; max-width: 510px; }
.feature-item { display: flex; gap: 16px; align-items: flex-start; padding: 16px 18px; border: 1px solid rgba(218, 255, 234, 0.14); border-radius: 14px; background: rgba(255, 255, 255, 0.055); backdrop-filter: blur(4px); }
.feature-dot { display: grid; place-items: center; flex: none; width: 34px; height: 34px; border-radius: 10px; color: #c8f9dc; background: rgba(204, 255, 224, 0.1); font-size: 11px; font-weight: 700; letter-spacing: 0.5px; }
.feature-item strong { display: block; font-size: 14px; font-weight: 600; margin-bottom: 4px; }
.feature-item p { margin: 0; font-size: 12px; line-height: 1.65; color: rgba(234, 255, 242, 0.64); }
.brand-foot { position: relative; z-index: 1; display: flex; align-items: center; gap: 13px; font-size: 11px; letter-spacing: 0.6px; color: rgba(235, 255, 243, 0.55); }
.brand-foot i { width: 3px; height: 3px; border-radius: 50%; background: rgba(221, 255, 235, 0.4); }
.form-panel { position: relative; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 40px 52px 26px; background: radial-gradient(circle at 84% 10%, rgba(105, 204, 149, 0.12), transparent 26%), #f5f8f5; }
.login-card { width: 100%; max-width: 430px; padding: 40px 39px 32px; background: #fff; border: 1px solid #e5eee8; border-radius: 22px; box-shadow: 0 24px 70px rgba(24, 82, 53, 0.11); }
.login-badge { display: inline-block; margin-bottom: 19px; padding: 5px 11px; color: #16794b; background: #eaf7ef; border-radius: 7px; font-size: 11px; font-weight: 700; letter-spacing: 1px; }
.login-card h2 { margin: 0; font-size: 30px; font-weight: 700; letter-spacing: -0.6px; color: #16251c; }
.login-desc { margin: 11px 0 29px; color: #7a8980; font-size: 13px; line-height: 1.7; }
.login-card :deep(.el-form-item) { margin-bottom: 20px; }
.login-card :deep(.el-form-item__label) { padding-bottom: 6px; color: #33483c; font-size: 12px; font-weight: 600; }
.login-card :deep(.el-input__wrapper) { min-height: 46px; padding: 0 13px; border-radius: 10px; background: #f9fbf9; box-shadow: 0 0 0 1px #dfe9e2 inset; }
.login-card :deep(.el-input__wrapper.is-focus) { background: #fff; box-shadow: 0 0 0 1px #16794b inset, 0 0 0 3px rgba(22, 121, 75, 0.08); }
.login-button { width: 100%; height: 46px; margin-top: 5px; border: none; border-radius: 10px; font-size: 14px; font-weight: 600; letter-spacing: 0.4px; box-shadow: 0 10px 22px rgba(22, 121, 75, 0.2); }
.button-arrow { margin-left: 7px; }
.demo-account { width: 100%; display: flex; align-items: center; gap: 10px; margin-top: 24px; padding: 11px 12px; text-align: left; cursor: pointer; color: #2b4436; background: #f5faf6; border: 1px dashed #c6decf; border-radius: 10px; transition: 0.2s; }
.demo-account:hover { background: #edf8f1; border-color: #76b793; }
.demo-icon { width: 30px; height: 30px; display: grid; place-items: center; flex: none; border-radius: 8px; background: #d8f1e2; color: #16794b; font-size: 12px; font-weight: 800; }
.demo-text { display: flex; flex-direction: column; line-height: 1.55; flex: 1; }
.demo-text strong { font-size: 11px; font-weight: 600; }
.demo-text em { font-size: 11px; color: #708278; font-style: normal; letter-spacing: 0.2px; }
.demo-action { font-size: 11px; color: #16794b; font-weight: 600; }
.login-note { margin: 18px 0 0; text-align: center; color: #9aa8a0; font-size: 11px; line-height: 1.6; }
.copyright { margin: 28px 0 0; color: #a3b0a8; font-size: 11px; letter-spacing: 0.2px; }
@media (max-width: 1120px) { .brand-panel { padding-left: 40px; padding-right: 40px; } .hero-copy h1 { font-size: 46px; } }
@media (max-width: 900px) { .login-page { grid-template-columns: 1fr; } .brand-panel { display: none; } .form-panel { padding: 30px 22px; } }
</style>