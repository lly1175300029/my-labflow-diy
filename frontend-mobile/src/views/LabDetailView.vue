<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { showFailToast, showSuccessToast } from "vant";
import { api } from "@/api";
import type { Availability, AvailabilitySlot, Lab } from "@/api/types";

const route = useRoute();
const router = useRouter();
const labId = Number(route.params.id);

const lab = ref<Lab | null>(null);
const availability = ref<Availability | null>(null);
const loadingLab = ref(true);
const loadingAvailability = ref(false);
const errorText = ref("");

const dates = ref<{ date: string; dayLabel: string; dateLabel: string }[]>([]);
const selectedDate = ref("");

const bookingVisible = ref(false);
const bookingSubmitting = ref(false);
const bookingForm = reactive({
  startTime: "",
  endTime: "",
  peopleNum: 1,
  purpose: "",
});

const slotLabels: Record<string, string> = {
  AVAILABLE: "可预约",
  FIXED: "固定课程",
  RESERVED: "已预约",
  PAST: "已过期",
  CLOSED: "未开放",
};

const selectedDateText = computed(() => {
  const found = dates.value.find((item) => item.date === selectedDate.value);
  return found ? `${found.date}（${found.dayLabel}）` : selectedDate.value;
});
const availableCount = computed(
  () => availability.value?.slots.filter((item) => item.status === "AVAILABLE").length ?? 0,
);

function formatDate(date: Date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function buildDates() {
  const weekdays = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"];
  const base = new Date();
  base.setHours(12, 0, 0, 0);
  dates.value = Array.from({ length: 7 }, (_, i) => {
    const d = new Date(base);
    d.setDate(base.getDate() + i);
    return {
      date: formatDate(d),
      dayLabel: i === 0 ? "今天" : i === 1 ? "明天" : weekdays[d.getDay()],
      dateLabel: `${d.getMonth() + 1}/${d.getDate()}`,
    };
  });
  selectedDate.value = dates.value[0]?.date || "";
}

async function loadLab() {
  loadingLab.value = true;
  try {
    lab.value = await api.getLab(labId);
  } catch {
    errorText.value = "机房不存在或暂未开放";
  } finally {
    loadingLab.value = false;
  }
}

async function loadAvailability() {
  if (!selectedDate.value) return;
  loadingAvailability.value = true;
  try {
    availability.value = await api.getAvailability(labId, selectedDate.value);
  } catch {
    availability.value = null;
  } finally {
    loadingAvailability.value = false;
  }
}

async function selectDate(date: string) {
  if (selectedDate.value === date) return;
  selectedDate.value = date;
  await loadAvailability();
}

function slotLabel(status: string) {
  return slotLabels[status] || status;
}

function openBooking(slot: AvailabilitySlot) {
  if (slot.status !== "AVAILABLE" || !lab.value) return;
  Object.assign(bookingForm, {
    startTime: slot.startTime,
    endTime: slot.endTime,
    peopleNum: 1,
    purpose: "",
  });
  bookingVisible.value = true;
}

async function submitBooking() {
  if (!lab.value || !availability.value) return;
  if (!bookingForm.startTime || !bookingForm.endTime) {
    showFailToast("请选择预约开始和结束时间");
    return;
  }
  if (bookingForm.startTime >= bookingForm.endTime) {
    showFailToast("结束时间必须晚于开始时间");
    return;
  }
  if (!bookingForm.purpose.trim()) {
    showFailToast("请填写预约用途");
    return;
  }
  if (bookingForm.peopleNum > lab.value.capacity) {
    showFailToast(`预约人数不能超过机房容量（${lab.value.capacity} 人）`);
    return;
  }
  bookingSubmitting.value = true;
  try {
    await api.addReservation({
      labId: lab.value.id,
      reserveDate: selectedDate.value,
      startTime: bookingForm.startTime,
      endTime: bookingForm.endTime,
      peopleNum: bookingForm.peopleNum,
      purpose: bookingForm.purpose.trim(),
    });
    bookingVisible.value = false;
    showSuccessToast("预约已提交，等待管理员审核");
    await loadAvailability();
  } catch {
    // 后端错误（409 固定课/已约冲突、400 超容量等）由拦截器提示
  } finally {
    bookingSubmitting.value = false;
  }
}

function goBack() {
  router.push("/home");
}

onMounted(async () => {
  buildDates();
  await loadLab();
  if (lab.value) await loadAvailability();
});
</script>

<template>
  <div class="detail-page">
    <header class="detail-nav">
      <button class="back-btn" type="button" aria-label="返回首页" @click="goBack"><van-icon name="arrow-left" /></button>
      <span class="nav-title">机房详情</span>
      <span class="nav-right">MY LABFLOW</span>
    </header>

    <div v-if="loadingLab" class="center-box"><van-loading size="20px" color="#16794b">正在读取机房信息...</van-loading></div>

    <div v-else-if="!lab" class="center-box">
      <van-empty image="error" :description="errorText || '机房暂未开放'" />
      <van-button size="small" round type="primary" @click="goBack">返回首页</van-button>
    </div>

    <template v-else>
      <section class="lab-head-card">
        <div class="lab-head-main">
          <span class="lab-badge">LABORATORY</span>
          <h1>{{ lab.labName }}</h1>
          <p>{{ lab.remark || "标准实验室机房，可在线预约使用。" }}</p>
        </div>
        <div class="lab-facts">
          <div><span class="fact-icon"><van-icon name="friends-o" /></span><div><small>最大容纳</small><strong>{{ lab.capacity }} 人</strong></div></div>
          <div><span class="fact-icon"><van-icon name="clock-o" /></span><div><small>每日开放</small><strong>{{ lab.openStart }}–{{ lab.openEnd }}</strong></div></div>
        </div>
      </section>

      <section class="date-section">
        <div class="section-head"><div><h2>选择日期</h2><p>可查看未来 7 天的空闲情况</p></div></div>
        <div class="date-strip">
          <button
            v-for="item in dates"
            :key="item.date"
            type="button"
            class="date-chip"
            :class="{ active: selectedDate === item.date }"
            @click="selectDate(item.date)"
          >
            <small>{{ item.dayLabel }}</small><strong>{{ item.dateLabel }}</strong>
          </button>
        </div>
      </section>

      <section class="calendar-card">
        <div class="calendar-head">
          <div><h2>{{ selectedDateText }} 空闲情况</h2><p v-if="availability">共 {{ availability.slots.length }} 个时段 · 可预约 {{ availableCount }} 个</p></div>
          <span class="legend"><i class="dot available"></i>可点即约</span>
        </div>

        <div v-if="loadingAvailability" class="slots-loading"><van-loading size="19px" color="#16794b">正在读取空闲日历...</van-loading></div>
        <div v-else-if="!availability" class="slots-loading"><van-empty description="暂时无法读取空闲日历" :image-size="64" /><van-button size="small" round type="primary" @click="loadAvailability">重新加载</van-button></div>
        <div v-else class="slot-grid">
          <button
            v-for="slot in availability.slots"
            :key="slot.startTime"
            type="button"
            class="slot-card"
            :class="'slot-' + slot.status.toLowerCase()"
            :disabled="slot.status !== 'AVAILABLE'"
            :title="slot.remark"
            @click="openBooking(slot)"
          >
            <strong>{{ slot.startTime }}<small>–{{ slot.endTime }}</small></strong>
            <span>{{ slotLabel(slot.status) }}</span>
          </button>
        </div>
        <p v-if="availability" class="calendar-note"><van-icon name="info-o" /> 可预约时段点一下即可填写人数和用途；固定课程、已通过预约不可点击。</p>
      </section>

      <div class="bottom-space"></div>

      <van-popup v-model:show="bookingVisible" position="bottom" round :style="{ maxHeight: '88vh' }">
        <div class="booking-sheet">
          <div class="sheet-head"><h2>提交预约</h2><button type="button" class="sheet-close" @click="bookingVisible = false"><van-icon name="cross" /></button></div>
          <div class="sheet-summary"><strong>{{ lab.labName }}</strong><span>{{ selectedDateText }} · {{ bookingForm.startTime }}–{{ bookingForm.endTime }}</span></div>

          <van-form @submit="submitBooking">
            <div class="time-fields">
              <label><span>开始时间</span><input v-model="bookingForm.startTime" type="time" :min="availability?.openStart" :max="availability?.openEnd" step="1800" /></label>
              <label><span>结束时间</span><input v-model="bookingForm.endTime" type="time" :min="availability?.openStart" :max="availability?.openEnd" step="1800" /></label>
            </div>
            <van-cell-group inset class="booking-fields">
              <van-field name="peopleNum" label="预约人数">
                <template #input><van-stepper v-model="bookingForm.peopleNum" :min="1" :max="lab.capacity" integer /></template>
              </van-field>
              <van-field v-model="bookingForm.purpose" name="purpose" type="textarea" rows="2" maxlength="200" show-word-limit label="预约用途" placeholder="例如：数据结构课程设计、算法实验..." />
            </van-cell-group>
            <p class="booking-tip">提交后进入管理员审核；待审核不会占用时段，是否通过以管理员审核为准。</p>
            <div class="sheet-actions">
              <van-button round plain class="cancel-btn" native-type="button" @click="bookingVisible = false">取消</van-button>
              <van-button round type="primary" native-type="submit" :loading="bookingSubmitting" loading-text="提交中..." class="submit-btn">提交预约</van-button>
            </div>
          </van-form>
        </div>
      </van-popup>
    </template>
  </div>
</template>

<style scoped>
.detail-page { min-height: 100vh; padding-bottom: 6px; background: #f4f7f4; }
.detail-nav { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 17px 17px 14px; }
.back-btn { display: grid; place-items: center; width: 33px; height: 33px; flex: none; padding: 0; border: 1px solid #dbe9df; border-radius: 11px; color: #2e6548; background: #fff; font-size: 17px; cursor: pointer; }
.nav-title { color: #263e30; font-size: 14px; font-weight: 650; }
.nav-right { color: #9ab0a1; font-size: 8px; font-weight: 700; letter-spacing: 1.1px; }
.center-box { display: flex; flex-direction: column; align-items: center; gap: 14px; padding: 80px 20px 20px; text-align: center; }
.center-box :deep(.van-empty__description) { color: #83948a; font-size: 12px; }
.lab-head-card { margin: 0 17px 18px; padding: 19px 17px 16px; border-radius: 19px; color: #fff; background: radial-gradient(circle at 91% 7%, rgba(177, 244, 203, 0.25), transparent 29%), linear-gradient(135deg, #104d34, #16794b 57%, #1c8459); box-shadow: 0 13px 25px rgba(16, 88, 54, 0.17); }
.lab-badge { display: inline-block; margin-bottom: 11px; padding: 4px 7px; border-radius: 6px; background: rgba(218, 255, 235, 0.15); color: #bcebd1; font-size: 8px; font-weight: 700; letter-spacing: 1.3px; }
.lab-head-main h1 { margin: 0; font-size: 23px; line-height: 1.4; font-weight: 650; letter-spacing: -0.2px; }
.lab-head-main p { margin: 8px 0 17px; color: rgba(230, 255, 240, 0.69); font-size: 11px; line-height: 1.7; }
.lab-facts { display: flex; gap: 21px; padding-top: 13px; border-top: 1px solid rgba(219, 255, 233, 0.16); }
.lab-facts > div { display: flex; align-items: center; gap: 8px; }
.fact-icon { display: grid; place-items: center; width: 27px; height: 27px; border-radius: 9px; color: #c5f4d8; background: rgba(217, 255, 234, 0.11); font-size: 15px; }
.lab-facts small { display: block; color: rgba(212, 249, 229, 0.62); font-size: 9px; }
.lab-facts strong { display: block; margin-top: 2px; color: #f0fff6; font-size: 11px; font-weight: 600; }
.section-head { margin: 0 3px 10px; }
.section-head h2 { margin: 0; color: #263f2f; font-size: 15px; font-weight: 650; }
.section-head p { margin: 4px 0 0; color: #92a298; font-size: 10px; }
.date-section { margin: 0 17px 15px; }
.date-strip { display: flex; gap: 8px; overflow-x: auto; padding: 2px 1px 4px; scrollbar-width: none; }
.date-strip::-webkit-scrollbar { display: none; }
.date-chip { display: flex; flex: 0 0 59px; flex-direction: column; align-items: center; padding: 10px 4px 9px; border: 1px solid #e1ece4; border-radius: 13px; background: #fff; cursor: pointer; }
.date-chip small { color: #8fa297; font-size: 9px; }
.date-chip strong { margin-top: 4px; color: #365441; font-size: 14px; font-weight: 650; }
.date-chip.active { border-color: #16794b; background: #16794b; box-shadow: 0 6px 14px rgba(22, 121, 75, 0.2); }
.date-chip.active small { color: #b8ebd0; }
.date-chip.active strong { color: #fff; }
.calendar-card { margin: 0 17px; padding: 17px 14px 13px; border: 1px solid #e2ece5; border-radius: 18px; background: #fff; }
.calendar-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; padding: 1px 2px 13px; }
.calendar-head h2 { margin: 0; color: #263f2f; font-size: 14px; font-weight: 650; }
.calendar-head p { margin: 4px 0 0; color: #92a298; font-size: 10px; }
.legend { display: inline-flex; align-items: center; gap: 4px; flex: none; padding-top: 2px; color: #82988b; font-size: 9px; }
.dot { display: inline-block; width: 6px; height: 6px; border-radius: 50%; }
.dot.available { background: #2fae76; }
.slots-loading { display: flex; flex-direction: column; align-items: center; gap: 11px; padding: 25px 0; }
.slots-loading :deep(.van-empty__description) { color: #8a9b90; font-size: 11px; }
.slot-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
.slot-card { display: flex; align-items: center; flex-direction: column; padding: 10px 4px 9px; border: 1px solid #dcebe2; border-radius: 11px; background: #f4fbf7; cursor: pointer; }
.slot-card strong { color: #1b6d49; font-size: 14px; font-weight: 650; font-family: "Consolas", "Menlo", monospace; }
.slot-card strong small { color: #6fa189; font-size: 10px; font-weight: 400; }
.slot-card span { margin-top: 4px; color: #3a936d; font-size: 9px; }
.slot-card:active { transform: scale(0.98); }
.slot-card.slot-fixed { border: 1px dashed #eddfc1; background: #fcf7ed; cursor: not-allowed; }
.slot-card.slot-fixed strong { color: #9c7a38; }
.slot-card.slot-fixed span { color: #b19055; }
.slot-card.slot-reserved { border-color: #dbe6f1; background: #f2f7fb; cursor: not-allowed; }
.slot-card.slot-reserved strong { color: #6d8aa7; }
.slot-card.slot-reserved span { color: #8aa2b9; }
.slot-card.slot-past, .slot-card.slot-closed { border-color: #e9eeea; background: #f6f8f6; cursor: not-allowed; }
.slot-card.slot-past strong, .slot-card.slot-closed strong { color: #a5b0a9; }
.slot-card.slot-past span, .slot-card.slot-closed span { color: #b1bbb5; }
.calendar-note { margin: 13px 2px 0; color: #95a69b; font-size: 9px; line-height: 1.65; }
.calendar-note :deep(.van-icon) { margin-right: 3px; }
.bottom-space { height: 19px; }
.booking-sheet { padding: 19px 15px 18px; background: #fff; }
.sheet-head { display: flex; align-items: center; justify-content: space-between; padding: 0 2px 13px; }
.sheet-head h2 { margin: 0; color: #223a2b; font-size: 18px; font-weight: 650; }
.sheet-close { display: grid; place-items: center; width: 29px; height: 29px; padding: 0; border: none; border-radius: 9px; background: #f0f5f1; color: #718a79; font-size: 16px; cursor: pointer; }
.sheet-summary { display: flex; flex-direction: column; gap: 4px; margin-bottom: 13px; padding: 11px 13px; border-radius: 12px; background: linear-gradient(100deg, #ecf9f1, #f5fbf7); }
.sheet-summary strong { color: #246444; font-size: 12px; font-weight: 650; }
.sheet-summary span { color: #658674; font-size: 10px; }
.time-fields { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 12px; }
.time-fields label { display: flex; flex-direction: column; gap: 5px; color: #5d7968; font-size: 11px; }
.time-fields input { height: 40px; padding: 0 10px; border: 1px solid #dce9e0; border-radius: 10px; color: #284c37; background: #fafdfb; font-family: inherit; font-size: 13px; outline: none; }
.time-fields input:focus { border-color: #6eac8b; box-shadow: 0 0 0 3px rgba(22, 121, 75, 0.08); }
.booking-fields { margin: 0 !important; border: 1px solid #e2ece5; border-radius: 12px !important; overflow: hidden; }
.booking-fields :deep(.van-cell) { padding: 10px 11px; }
.booking-fields :deep(.van-field__label) { width: 66px; color: #557262; font-size: 12px; }
.booking-fields :deep(.van-field__control) { color: #2b4937; font-size: 12px; }
.booking-tip { margin: 11px 4px 15px; color: #98a89e; font-size: 10px; line-height: 1.7; }
.sheet-actions { display: grid; grid-template-columns: 0.7fr 1.3fr; gap: 10px; }
.cancel-btn { height: 42px; font-size: 13px; }
.submit-btn { height: 42px; font-size: 13px; font-weight: 600; }
</style>