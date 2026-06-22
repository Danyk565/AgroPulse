package com.agropulse.field.service;

import com.agropulse.field.dto.ReportContentDto;
import com.agropulse.field.dto.ReportContentDto.Row;
import com.agropulse.field.dto.ReportContentDto.Section;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Выгрузка отчёта в Excel (.xlsx) из структурированного содержимого ({@link ReportContentService}). */
@Service
public class ReportExcelService {

    private final ReportContentService contentService;

    public ReportExcelService(ReportContentService contentService) {
        this.contentService = contentService;
    }

    public byte[] export(UUID reportId, UUID userId) {
        ReportContentDto content = contentService.build(reportId, userId);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            var sheet = wb.createSheet("Отчёт");
            sheet.setColumnWidth(0, 11000);
            sheet.setColumnWidth(1, 12000);

            CellStyle titleStyle = style(wb, 14, true);
            CellStyle sectionStyle = style(wb, 12, true);
            CellStyle keyStyle = style(wb, 11, true);
            CellStyle valStyle = style(wb, 11, false);

            int[] r = {0};
            write(sheet, r, 0, "AgroPulse — Отчёт по полю", titleStyle);
            String subtitle = content.fieldName() + (content.cropName() != null ? " · " + content.cropName() : "");
            write(sheet, r, 0, subtitle, valStyle);
            r[0]++;

            for (Section s : content.sections()) {
                write(sheet, r, 0, s.title(), sectionStyle);
                for (Row row : s.rows()) {
                    var sheetRow = sheet.createRow(r[0]++);
                    Cell c0 = sheetRow.createCell(0);
                    c0.setCellValue(row.label());
                    c0.setCellStyle(keyStyle);
                    Cell c1 = sheetRow.createCell(1);
                    c1.setCellValue(row.value());
                    c1.setCellStyle(valStyle);
                }
                r[0]++;
            }

            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Не удалось сформировать Excel");
        }
    }

    private void write(org.apache.poi.ss.usermodel.Sheet sheet, int[] r, int col, String value, CellStyle style) {
        var row = sheet.createRow(r[0]++);
        Cell c = row.createCell(col);
        c.setCellValue(value);
        c.setCellStyle(style);
    }

    private CellStyle style(Workbook wb, int size, boolean bold) {
        Font font = wb.createFont();
        font.setBold(bold);
        font.setFontHeightInPoints((short) size);
        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        style.setWrapText(true);
        return style;
    }
}
