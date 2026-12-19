package com.estimateai.export;

import com.estimateai.comparison.domain.ComparisonSession;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

@Service
public class ReportExportService {

    public byte[] pdf(ComparisonSession session) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();
            document.add(new Paragraph("AI Estimate Analysis"));
            document.add(new Paragraph("Comparison: " + session.getTitle()));
            document.add(new Paragraph("Scoring version: " + session.getScoringVersion()));
            document.add(new Paragraph(String.valueOf(session.getAnalysisPayload().get("recommendations"))));
            document.add(new Paragraph("AI disclaimer: Extraction is assistive. Totals and scores are calculated by the backend. Verify original documents before accepting a vendor."));
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public byte[] excel(ComparisonSession session) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String name : List.of("Summary", "Price Comparison", "Item Comparison", "Specifications", "Risks", "Scoring", "Raw Data")) {
                XSSFSheet sheet = wb.createSheet(name);
                Row header = sheet.createRow(0);
                header.createCell(0).setCellValue(name);
                header.createCell(1).setCellValue(String.valueOf(session.getAnalysisPayload().getOrDefault(name.toLowerCase().replace(" ", ""), session.getAnalysisPayload())));
            }
            Map<String, Object> analysis = session.getAnalysisPayload();
            XSSFSheet summary = wb.getSheet("Summary");
            summary.createRow(1).createCell(0).setCellValue(String.valueOf(analysis.get("recommendations")));
            XSSFSheet risks = wb.getSheet("Risks");
            risks.createRow(1).createCell(0).setCellValue(String.valueOf(analysis.get("risks")));
            XSSFSheet scoring = wb.getSheet("Scoring");
            scoring.createRow(1).createCell(0).setCellValue(String.valueOf(analysis.get("scores")));
            XSSFSheet raw = wb.getSheet("Raw Data");
            raw.createRow(1).createCell(0).setCellValue(String.valueOf(analysis.get("estimates")));
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
