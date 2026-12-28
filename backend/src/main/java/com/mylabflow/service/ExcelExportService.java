package com.mylabflow.service;

import com.mylabflow.vo.ReservationVO;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelExportService {

    private static final String[] HEADERS = {
            "预约编号", "申请人账号", "申请人姓名", "机房", "预约日期", "开始时间", "结束时间",
            "预约人数", "预约用途", "提交时间", "当前状态", "审核意见", "审核时间"
    };
    private static final int[] WIDTHS = {10, 16, 14, 22, 14, 11, 11, 11, 32, 21, 11, 30, 21};
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public byte[] export(List<ReservationVO> rows) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("预约记录");
            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, HEADERS.length - 1));

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.SEA_GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            Row header = sheet.createRow(0);
            header.setHeightInPoints(26);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, Math.min(255, WIDTHS[i] + 4) * 256);
            }

            int rowIndex = 1;
            for (ReservationVO item : rows) {
                Row row = sheet.createRow(rowIndex++);
                int col = 0;
                row.createCell(col++).setCellValue(item.getId() == null ? "" : String.valueOf(item.getId()));
                row.createCell(col++).setCellValue(nullToEmpty(item.getUsername()));
                row.createCell(col++).setCellValue(nullToEmpty(item.getRealName()));
                row.createCell(col++).setCellValue(nullToEmpty(item.getLabName()));
                row.createCell(col++).setCellValue(item.getReserveDate() == null ? "" : item.getReserveDate().toString());
                row.createCell(col++).setCellValue(item.getStartTime() == null ? "" : item.getStartTime().format(TIME));
                row.createCell(col++).setCellValue(item.getEndTime() == null ? "" : item.getEndTime().format(TIME));
                row.createCell(col++).setCellValue(item.getPeopleNum() == null ? 0 : item.getPeopleNum());
                row.createCell(col++).setCellValue(nullToEmpty(item.getPurpose()));
                row.createCell(col++).setCellValue(item.getCreateTime() == null ? "" : item.getCreateTime().format(DATE_TIME));
                row.createCell(col++).setCellValue(statusLabel(item.getAuditStatus()));
                row.createCell(col++).setCellValue(nullToEmpty(item.getAuditMsg()));
                row.createCell(col).setCellValue(item.getAuditTime() == null ? "" : item.getAuditTime().format(DATE_TIME));
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("生成 Excel 失败", ex);
        }
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String statusLabel(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "已驳回";
            case 3 -> "已取消";
            default -> "未知";
        };
    }
}