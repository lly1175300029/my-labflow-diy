<template>
  <div class="mobile-layout">
    <main class="mobile-content">
      <router-view v-slot="{ Component }">
        <transition name="mobile-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <van-tabbar
      route
      replace
      placeholder
      safe-area-inset-bottom
      active-color="#16794b"
      inactive-color="#94a49a"
    >
      <van-tabbar-item to="/home" icon="home-o">首页</van-tabbar-item>
      <van-tabbar-item to="/reservations" icon="orders-o">我的预约</van-tabbar-item>
      <van-tabbar-item to="/profile" icon="user-o">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<style scoped>
.mobile-layout { min-height: 100vh; background: var(--lab-bg); }
.mobile-content { padding-bottom: 8px; }
.mobile-layout :deep(.van-tabbar) { border-top: 1px solid #e8f0ea; box-shadow: 0 -5px 20px rgba(28, 75, 47, 0.04); }
.mobile-layout :deep(.van-tabbar-item__text) { font-size: 10px; }
.mobile-fade-enter-active, .mobile-fade-leave-active { transition: opacity 0.16s ease, transform 0.16s ease; }
.mobile-fade-enter-from { opacity: 0; transform: translateY(5px); }
.mobile-fade-leave-to { opacity: 0; transform: translateY(-3px); }
</style>