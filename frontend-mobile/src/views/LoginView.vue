<script setup lang="ts">
import { reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { showFailToast, showSuccessToast, showToast } from "vant";
import { api } from "@/api";
import { setAuth } from "@/stores/auth";

const router = useRouter();
const route = useRoute();
const loading = ref(false);
const form = reactive({
  username: "student01",
  password: "Student@123456",
});

function fillDemo() {
  form.username = "student01";
  form.password = "Student@123456";
  showToast("已填入演示学生账号");
}

async function submit() {
  if (!form.username.trim()) {
    showFailToast("请输入登录账号");
    return;
  }
  if (!form.password) {
    showFailToast("请输入密码");
    return;
  }
  loading.value = true;
  try {
    const result = await api.login({ username: form.username.trim(), password: form.password });
    if (result.user.role !== 0) {
      showFailToast("学生端仅支持学生账号登录，管理员请使用 PC 后台");
      return;
    }
    setAuth(result);
    showSuccessToast(`欢迎回来，${result.user.realName}`);
    const redirect = typeof route.query.redirect === "string" ? route.query.redirect : "/home";
    await router.replace(redirect);
  } catch {
    // 登录失败（401 密码错误/账号禁用等）由拦截器显示错误信息
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-page">
    <section class="login-hero">
      <div class="hero-orb orb-one"></div>
      <div class="hero-orb orb-two"></div>

      <div class="brand-row">
        <span class="brand-mark">ML</span>
        <div>
          <div class="brand-name">My LabFlow</div>
          <div class="brand-sub">STUDENT MOBILE</div>
        </div>
      </div>

      <div class="hero-copy">
        <p class="eyebrow">YOUR CAMPUS, YOUR TIME</p>
        <h1>预约实验室，<br />把时间留给<br /><span>真正重要的事。</span></h1>
        <p class="lead">选一间合适的机房，挑一个空闲的时段，剩下的流程交给 My LabFlow。</p>
      </div>

      <div class="hero-foot">
        <span>机房实时空闲</span><i></i><span>在线提交预约</span><i></i><span>进度随时可查</span>
      </div>
    </section>

    <section class="login-panel">
      <div class="login-card">
        <div class="login-title-row">
          <div><h2>学生登录</h2><p>使用管理员为你创建的账号登录</p></div>
          <span class="title-badge">STUDENT</span>
        </div>

        <van-form @submit="submit">
          <van-cell-group inset class="form-group">
            <van-field
              v-model="form.username"
              name="username"
              label="账号"
              placeholder="请输入学号 / 账号"
              left-icon="manager-o"
              autocomplete="username"
              clearable
            />
            <van-field
              v-model="form.password"
              type="password"
              name="password"
              label="密码"
              placeholder="请输入密码"
              left-icon="lock"
              autocomplete="current-password"
              clearable
            />
          </van-cell-group>

          <p class="form-note">管理员请使用 PC 管理后台，不要在这里登录。</p>

          <van-button
            round
            block
            type="primary"
            native-type="submit"
            :loading="loading"
            loading-text="登录中..."
            class="login-button"
          >
            登录学生端
          </van-button>
        </van-form>

        <button class="demo-card" type="button" @click="fillDemo">
          <span class="demo-icon">D</span>
          <span class="demo-text"><strong>演示学生账号</strong><em>student01&nbsp;&nbsp;/&nbsp;&nbsp;Student@123456</em></span>
          <span class="demo-action">一键填入</span>
        </button>

        <p class="login-bottom">登录即表示你使用本人账号进行实验室预约。</p>
      </div>
      <p class="copyright">My LabFlow · 从零构建的实验室预约系统</p>
    </section>
  </div>
</template>

<style scoped>
.login-page { min-height: 100vh; background: #f4f7f4; }
.login-hero { position: relative; overflow: hidden; padding: 27px 22px 61px; color: #fff; background: radial-gradient(circle at 92% 6%, rgba(148, 242, 185, 0.3), transparent 30%), linear-gradient(145deg, #0e5b39 0%, #16794b 52%, #145e40 100%); border-radius: 0 0 30px 30px; }
.hero-orb { position: absolute; border-radius: 50%; pointer-events: none; }
.orb-one { width: 220px; height: 220px; right: -91px; top: 139px; border: 1px solid rgba(255, 255, 255, 0.16); box-shadow: 0 0 0 29px rgba(255, 255, 255, 0.025), 0 0 0 58px rgba(255, 255, 255, 0.018); }
.orb-two { width: 93px; height: 93px; right: 23px; bottom: 22px; background: rgba(197, 251, 217, 0.075); }
.brand-row { position: relative; z-index: 1; display: flex; align-items: center; gap: 10px; }
.brand-mark { display: grid; place-items: center; width: 37px; height: 37px; border-radius: 12px; color: #11633d; background: #e1f9eb; font-size: 13px; font-weight: 800; letter-spacing: -0.5px; }
.brand-name { font-size: 16px; font-weight: 650; letter-spacing: 0.1px; }
.brand-sub { margin-top: 3px; color: rgba(226, 255, 239, 0.56); font-size: 8px; font-weight: 600; letter-spacing: 1.8px; }
.hero-copy { position: relative; z-index: 1; margin-top: 38px; }
.eyebrow { margin: 0 0 12px; color: #a9e9c4; font-size: 9px; font-weight: 700; letter-spacing: 2.1px; }
.hero-copy h1 { margin: 0; font-size: 30px; line-height: 1.42; font-weight: 650; letter-spacing: -0.8px; }
.hero-copy h1 span { color: #b4f1cc; }
.lead { max-width: 285px; margin: 15px 0 0; color: rgba(233, 255, 242, 0.7); font-size: 12px; line-height: 1.8; }
.hero-foot { position: relative; z-index: 1; display: flex; align-items: center; gap: 9px; margin-top: 23px; color: rgba(225, 251, 236, 0.72); font-size: 10px; }
.hero-foot i { width: 3px; height: 3px; border-radius: 50%; background: rgba(217, 254, 233, 0.5); }
.login-panel { position: relative; padding: 0 16px 26px; margin-top: -31px; }
.login-card { position: relative; z-index: 2; padding: 23px 19px 21px; border: 1px solid #e5eee8; border-radius: 22px; background: #fff; box-shadow: 0 16px 39px rgba(24, 82, 53, 0.11); }
.login-title-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; margin-bottom: 17px; }
.login-title-row h2 { margin: 0; color: #1c3224; font-size: 21px; font-weight: 650; letter-spacing: -0.3px; }
.login-title-row p { margin: 6px 0 0; color: #8b9c91; font-size: 11px; }
.title-badge { padding: 4px 7px; border-radius: 6px; color: #16794b; background: #eaf7ef; font-size: 8px; font-weight: 700; letter-spacing: 1.1px; }
.form-group { margin: 0 !important; border: 1px solid #e4ede7; border-radius: 13px !important; overflow: hidden; background: #fbfdfb; }
.form-group :deep(.van-cell) { padding: 12px 13px; background: #fbfdfb; }
.form-group :deep(.van-cell::after) { left: 13px; right: 13px; border-color: #eaf1ec; }
.form-group :deep(.van-field__label) { width: 43px; color: #5c7564; font-size: 12px; font-weight: 500; }
.form-group :deep(.van-field__control) { color: #213a2a; font-size: 13px; }
.form-group :deep(.van-field__left-icon) { margin-right: 7px; color: #7fa28b; font-size: 16px; }
.form-note { margin: 11px 3px 16px; color: #9ba9a0; font-size: 10px; line-height: 1.6; }
.login-button { height: 45px; font-size: 14px; font-weight: 600; letter-spacing: 0.4px; box-shadow: 0 9px 18px rgba(22, 121, 75, 0.18); }
.demo-card { display: flex; align-items: center; gap: 9px; width: 100%; margin-top: 16px; padding: 9px 10px; text-align: left; border: 1px dashed #c8dfd1; border-radius: 11px; background: #f5faf6; cursor: pointer; }
.demo-icon { display: grid; place-items: center; width: 26px; height: 26px; flex: none; border-radius: 8px; color: #16794b; background: #dcf3e5; font-size: 11px; font-weight: 800; }
.demo-text { display: flex; flex: 1; flex-direction: column; line-height: 1.55; }
.demo-text strong { color: #416150; font-size: 10px; font-weight: 600; }
.demo-text em { color: #7f9486; font-size: 10px; font-style: normal; letter-spacing: 0.1px; }
.demo-action { color: #16794b; font-size: 10px; font-weight: 600; white-space: nowrap; }
.login-bottom { margin: 16px 0 0; text-align: center; color: #9daaa2; font-size: 10px; }
.copyright { margin: 17px 0 0; text-align: center; color: #a5b1a9; font-size: 10px; }
</style>