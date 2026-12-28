import { createRouter, createWebHistory, type RouteRecordRaw } from "vue-router";
import { TOKEN_KEY, USER_KEY } from "@/api/http";

const routes: RouteRecordRaw[] = [
  {
    path: "/login",
    name: "login",
    component: () => import("@/views/LoginView.vue"),
    meta: { public: true, title: "登录" },
  },
  {
    path: "/",
    component: () => import("@/layouts/AdminLayout.vue"),
    redirect: "/dashboard",
    children: [
      {
        path: "dashboard",
        name: "dashboard",
        component: () => import("@/views/DashboardView.vue"),
        meta: { title: "首页概览" },
      },
      {
        path: "labs",
        name: "labs",
        component: () => import("@/views/LabsView.vue"),
        meta: { title: "机房管理" },
      },
      {
        path: "fixed-schedules",
        name: "fixedSchedules",
        component: () => import("@/views/FixedSchedulesView.vue"),
        meta: { title: "固定课程时段" },
      },
      {
        path: "reservations",
        name: "reservations",
        component: () => import("@/views/ReservationsView.vue"),
        meta: { title: "预约管理" },
      },
      {
        path: "users",
        name: "users",
        component: () => import("@/views/UsersView.vue"),
        meta: { title: "用户管理" },
      },
      {
        path: "profile",
        name: "profile",
        component: () => import("@/views/ProfileView.vue"),
        meta: { title: "个人中心" },
      },
    ],
  },
  { path: "/:pathMatch(.*)*", redirect: "/dashboard" },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

router.beforeEach((to) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (to.meta.public) {
    if (to.path === "/login" && token) return "/dashboard";
    return true;
  }
  if (!token) {
    return { path: "/login", query: { redirect: to.fullPath } };
  }
  try {
    const user = JSON.parse(localStorage.getItem(USER_KEY) || "null");
    if (user && user.role !== 1) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      return "/login";
    }
  } catch {
    return "/login";
  }
  return true;
});

router.afterEach((to) => {
  document.title = `${to.meta.title || "后台"} · My LabFlow`;
});

export default router;