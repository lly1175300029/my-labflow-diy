package com.mylabflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mylabflow.common.TimeProvider;
import com.mylabflow.entity.Lab;
import com.mylabflow.entity.Reservation;
import com.mylabflow.mapper.LabMapper;
import com.mylabflow.mapper.ReservationMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TimeProvider timeProvider;
    @Autowired
    private ReservationMapper reservationMapper;
    @Autowired
    private LabMapper labMapper;

    @Test
    void studentCanSubmitAndSeeOwnPendingReservationsAndPendingDoesNotBlock() throws Exception {
        String studentToken = token("student01", "Student@123456");
        LocalDate date = timeProvider.today().plusDays(5);

        MvcResult first = mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, date, "14:00", "16:00", 4, "我的图算法课程设计"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value(0))
                .andExpect(jsonPath("$.data.labName").value("人工智能实验室 405"))
                .andExpect(jsonPath("$.data.realName").value("林小满"))
                .andExpect(jsonPath("$.data.startTime").value("14:00"))
                .andReturn();
        long firstId = read(first).at("/data/id").asLong();

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, date, "14:00", "16:00", 2, "第二位同学也申请同一时段"))))
                .andExpect(status().isOk());

        MvcResult myResult = mockMvc.perform(get("/api/reservation/my").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        String myBody = myResult.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(myBody).contains("我的图算法课程设计");
        assertThat(firstId).isPositive();

        JsonNode availability = getJson("/api/reservation/availability?labId=3&date=" + date, studentToken);
        assertThat(slotStatus(availability.at("/data/slots"), "14:00")).isEqualTo("AVAILABLE");
    }

    @Test
    void addRejectsCapacityPastTimeRangeOpenHoursAndDisabledLab() throws Exception {
        String token = token("student01", "Student@123456");
        LocalDate date = timeProvider.today().plusDays(5);

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, date, "10:00", "11:00", 41, "人数超过容量"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("预约人数不能超过机房容量（40 人）"));

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, timeProvider.today().minusDays(1), "10:00", "11:00", 2, "过去的日期"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("不能预约过去的日期"));

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, date, "10:00", "10:00", 2, "开始和结束相同"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("结束时间必须晚于开始时间"));

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, date, "08:00", "09:00", 2, "太早"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("预约时段需在机房开放时间内（09:00–21:00）"));

        Lab lab = labMapper.selectById(3L);
        lab.setStatus(0);
        labMapper.updateById(lab);

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, date, "10:00", "11:00", 2, "机房禁用"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该机房暂未开放，无法预约"));
    }

    @Test
    void fixedCourseConflictAndAdjacentSlotRulesWork() throws Exception {
        String token = token("student01", "Student@123456");
        LocalDate monday = timeProvider.today().plusWeeks(1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(1L, monday, "09:00", "10:30", 2, "和固定课重叠"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("该时段与课程固定占用冲突，请选择其他时段"));

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(1L, monday, "10:00", "11:00", 2, "相邻时段可以预约"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startTime").value("10:00"));
    }

    @Test
    void approvedConflictAndAvailabilityStatesWork() throws Exception {
        String token = token("student01", "Student@123456");
        LocalDate reservedDate = timeProvider.today().plusDays(2);

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(2L, reservedDate, "15:00", "17:00", 2, "和已通过预约重叠"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("该时段已被预约，请选择其他时段"));

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(2L, reservedDate, "16:00", "17:00", 2, "相邻已通过时段之后"))))
                .andExpect(status().isOk());

        JsonNode lab2Availability = getJson("/api/reservation/availability?labId=2&date=" + reservedDate, token);
        JsonNode lab2Slots = lab2Availability.at("/data/slots");
        assertThat(slotStatus(lab2Slots, "14:00")).isEqualTo("RESERVED");
        assertThat(slotStatus(lab2Slots, "15:00")).isEqualTo("RESERVED");
        assertThat(slotStatus(lab2Slots, "16:00")).isEqualTo("AVAILABLE");

        LocalDate monday = timeProvider.today().plusWeeks(1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        JsonNode lab1Availability = getJson("/api/reservation/availability?labId=1&date=" + monday, token);
        JsonNode lab1Slots = lab1Availability.at("/data/slots");
        assertThat(lab1Slots.size()).isEqualTo(14);
        assertThat(slotStatus(lab1Slots, "08:00")).isEqualTo("FIXED");
        assertThat(slotRemark(lab1Slots, "08:00")).isEqualTo("数据结构（固定课程）");
        assertThat(slotStatus(lab1Slots, "10:00")).isEqualTo("AVAILABLE");
    }

    @Test
    void auditRechecksConflictAndRejectRequiresReason() throws Exception {
        String adminToken = token("liluyao", "2024211717");
        LocalDate date = timeProvider.today().plusDays(6);

        Reservation first = insertPending(3L, 3L, date, "10:00", "12:00", "第一条待审核");
        Reservation second = insertPending(3L, 4L, date, "11:00", "13:00", "第二条待审核");

        mockMvc.perform(put("/api/reservation/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", first.getId(), "auditStatus", 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value(1))
                .andExpect(jsonPath("$.data.auditTime").isNotEmpty());

        mockMvc.perform(put("/api/reservation/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", second.getId(), "auditStatus", 1))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("该时段已被预约，请选择其他时段"));
        assertThat(reservationMapper.selectById(second.getId()).getAuditStatus()).isZero();

        mockMvc.perform(put("/api/reservation/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", second.getId(), "auditStatus", 2, "auditMsg", "   "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("驳回预约时必须填写驳回原因"));

        Map<String, Object> reject = new HashMap<>();
        reject.put("id", second.getId());
        reject.put("auditStatus", 2);
        reject.put("auditMsg", "  请补充实验设备需求  ");
        mockMvc.perform(put("/api/reservation/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(reject)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value(2))
                .andExpect(jsonPath("$.data.auditMsg").value("请补充实验设备需求"));

        mockMvc.perform(put("/api/reservation/audit")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", second.getId(), "auditStatus", 1))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("仅待审核的预约可以审核"));
    }

    @Test
    void studentCanOnlyCancelOwnPendingReservation() throws Exception {
        String student1 = token("student01", "Student@123456");
        String student2 = token("student02", "Student@123456");

        mockMvc.perform(put("/api/reservation/cancel")
                        .header("Authorization", "Bearer " + student2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", 1))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("预约不存在"));

        mockMvc.perform(put("/api/reservation/cancel")
                        .header("Authorization", "Bearer " + student1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.auditStatus").value(3))
                .andExpect(jsonPath("$.data.auditTime").isNotEmpty());

        mockMvc.perform(put("/api/reservation/cancel")
                        .header("Authorization", "Bearer " + student1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", 1))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("仅待审核的预约可以取消"));

        Reservation approved = insertPending(3L, 3L, timeProvider.today().plusDays(7),
                "10:00", "11:00", "自己的已通过预约");
        approved.setAuditStatus(1);
        approved.setAuditTime(timeProvider.now());
        reservationMapper.updateById(approved);

        mockMvc.perform(put("/api/reservation/cancel")
                        .header("Authorization", "Bearer " + student1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("id", approved.getId()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("仅待审核的预约可以取消"));
    }

    @Test
    void availabilityMarksPastAndClosedAndRoleGuardsWork() throws Exception {
        String studentToken = token("student01", "Student@123456");
        String adminToken = token("liluyao", "2024211717");

        JsonNode past = getJson("/api/reservation/availability?labId=3&date=" + timeProvider.today().minusDays(1), studentToken);
        assertThat(past.at("/data/slots").size()).isGreaterThan(0);
        for (JsonNode slot : past.at("/data/slots")) {
            assertThat(slot.at("/status").asText()).isEqualTo("PAST");
        }

        Lab lab = labMapper.selectById(3L);
        lab.setStatus(0);
        labMapper.updateById(lab);
        JsonNode closed = getJson("/api/reservation/availability?labId=3&date=" + timeProvider.today().plusDays(5), studentToken);
        assertThat(closed.at("/data/open").asBoolean()).isFalse();
        for (JsonNode slot : closed.at("/data/slots")) {
            assertThat(slot.at("/status").asText()).isEqualTo("CLOSED");
        }

        mockMvc.perform(post("/api/reservation/add")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(booking(3L, timeProvider.today().plusDays(5), "10:00", "11:00", 2, "管理员不能提交"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reservation/all").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    private String token(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return read(result).at("/data/token").asText();
    }

    private JsonNode getJson(String url, String token) throws Exception {
        MvcResult result = mockMvc.perform(get(url).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return read(result);
    }

    private Map<String, Object> booking(Long labId, LocalDate date, String start, String end,
                                        int peopleNum, String purpose) {
        Map<String, Object> body = new HashMap<>();
        body.put("labId", labId);
        body.put("reserveDate", date.toString());
        body.put("startTime", start);
        body.put("endTime", end);
        body.put("peopleNum", peopleNum);
        body.put("purpose", purpose);
        return body;
    }

    private Reservation insertPending(Long labId, Long userId, LocalDate date, String start, String end, String purpose) {
        Reservation reservation = new Reservation();
        reservation.setLabId(labId);
        reservation.setUserId(userId);
        reservation.setReserveDate(date);
        reservation.setStartTime(LocalTime.parse(start));
        reservation.setEndTime(LocalTime.parse(end));
        reservation.setPeopleNum(2);
        reservation.setPurpose(purpose);
        reservation.setAuditStatus(0);
        reservation.setCreateTime(timeProvider.now());
        reservationMapper.insert(reservation);
        return reservation;
    }

    private String slotStatus(JsonNode slots, String startTime) {
        for (JsonNode slot : slots) {
            if (startTime.equals(slot.at("/startTime").asText())) {
                return slot.at("/status").asText();
            }
        }
        return null;
    }

    private String slotRemark(JsonNode slots, String startTime) {
        for (JsonNode slot : slots) {
            if (startTime.equals(slot.at("/startTime").asText())) {
                return slot.at("/remark").asText();
            }
        }
        return null;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}