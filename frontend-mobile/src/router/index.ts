import { createRouter, createWebHistory, type RouteRecordRaw } from "vue-router";
import { TOKEN_KEY, USER_KEY } from "@/api/http";

const routes: RouteRecordRaw[] = [
  {
    path: "/login",
    name: "login",
    component: () => import("@/views/LoginView.vue"),
    meta: { public: true, title: "学生登录" },
  },
  {
    path: "/",
    component: () => import("@/layouts/MobileLayout.vue"),
    redirect: "/home",
    children: [
      {
        path: "home",
        name: "home",
        component: () => import("@/views/HomeView.vue"),
        meta: { title: "首页" },
      },
      {
        path: "labs/:id",
        name: "labDetail",
        component: () => import("@/views/LabDetailView.vue"),
        meta: { title: "机房详情" },
      },
      {
        path: "reservations",
        name: "myReservations",
        component: () => import("@/views/ReservationsView.vue"),
        meta: { title: "我的预约" },
      },
      {
        path: "profile",
        name: "profile",
        component: () => import("@/views/ProfileView.vue"),
        meta: { title: "我的" },
      },
    ],
  },
  { path: "/:pathMatch(.*)*", redirect: "/home" },
];

const router = createRouter({
  history: createWebHistory("/h5/"),
  routes,
});

router.beforeEach((to) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (to.meta.public) {
    if (to.path === "/login" && token) {
      try {
        const user = JSON.parse(localStorage.getItem(USER_KEY) || "null");
        if (user?.role === 0) return "/home";
      } catch {
        // 本地缓存异常时继续进入登录页
      }
    }
    return true;
  }
  if (!token) {
    return { path: "/login", query: { redirect: to.fullPath } };
  }
  try {
    const user = JSON.parse(localStorage.getItem(USER_KEY) || "null");
    if (!user || user.role !== 0) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      return "/login";
    }
  } catch {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    return "/login";
  }
  return true;
});

router.afterEach((to) => {
  document.title = `${to.meta.title || "首页"} · My LabFlow`;
});

export default router;