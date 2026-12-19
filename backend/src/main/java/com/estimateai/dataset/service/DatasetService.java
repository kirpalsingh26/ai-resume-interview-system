package com.estimateai.dataset.service;

import com.estimateai.common.exception.ApiException;
import com.estimateai.dataset.domain.Dataset;
import com.estimateai.dataset.domain.DatasetRow;
import com.estimateai.dataset.repository.DatasetRepository;
import com.estimateai.dataset.repository.DatasetRowRepository;
import com.estimateai.security.AuthenticatedUser;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DatasetService {

    private final DatasetRepository datasets;
    private final DatasetRowRepository rows;

    public DatasetService(DatasetRepository datasets, DatasetRowRepository rows) {
        this.datasets = datasets;
        this.rows = rows;
    }

    @Transactional
    public Map<String, Object> preview(AuthenticatedUser user, MultipartFile file) {
        ParsedSheet parsed = parse(file);
        Dataset dataset = new Dataset();
        dataset.setUserId(user.getId());
        dataset.setName(file.getOriginalFilename());
        dataset.setStatus("PREVIEW");
        datasets.save(dataset);
        return Map.of(
                "datasetId", dataset.getId(),
                "headers", parsed.headers,
                "preview", parsed.preview,
                "suggestedMap", parsed.suggested
        );
    }

    @Transactional
    public Dataset importRows(AuthenticatedUser user, UUID datasetId, Map<String, String> columnMap) {
        Dataset dataset = datasets.findByIdAndUserId(datasetId, user.getId()).orElseThrow(() -> ApiException.notFound("Dataset"));
        dataset.setColumnMap(columnMap);
        dataset.setStatus("IMPORTED");
        datasets.save(dataset);
        return dataset;
    }

    @Transactional
    public Dataset commit(AuthenticatedUser user, UUID datasetId, MultipartFile file, Map<String, String> columnMap) {
        Dataset dataset = datasets.findByIdAndUserId(datasetId, user.getId()).orElseThrow(() -> ApiException.notFound("Dataset"));
        ParsedSheet parsed = parse(file);
        int index = 0;
        for (Map<String, String> raw : parsed.allRows) {
            Map<String, Object> mapped = new HashMap<>();
            for (var entry : columnMap.entrySet()) {
                mapped.put(entry.getValue(), raw.get(entry.getKey()));
            }
            DatasetRow row = new DatasetRow();
            row.setDatasetId(dataset.getId());
            row.setRowIndex(index++);
            row.setPayload(mapped);
            rows.save(row);
        }
        dataset.setColumnMap(columnMap);
        dataset.setRowCount(index);
        dataset.setStatus("READY");
        return datasets.save(dataset);
    }

    private ParsedSheet parse(MultipartFile file) {
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw ApiException.badRequest("EMPTY_SHEET", "The spreadsheet has no header row.");
            }
            List<String> headers = new ArrayList<>();
            headerRow.forEach(cell -> headers.add(formatter.formatCellValue(cell)));
            List<Map<String, String>> all = new ArrayList<>();
            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> map = new LinkedHashMap<>();
                boolean empty = true;
                for (int c = 0; c < headers.size(); c++) {
                    String value = formatter.formatCellValue(row.getCell(c));
                    map.put(headers.get(c), value);
                    if (!value.isBlank()) empty = false;
                }
                if (!empty) all.add(map);
            }
            Map<String, String> suggested = new LinkedHashMap<>();
            for (String header : headers) {
                String key = header.toLowerCase();
                if (key.contains("product") || key.contains("name")) suggested.put(header, "productName");
                else if (key.contains("price") || key.equals("rate")) suggested.put(header, "price");
                else if (key.contains("qty") || key.contains("quantity")) suggested.put(header, "quantity");
                else if (key.contains("brand")) suggested.put(header, "brand");
                else if (key.contains("warranty")) suggested.put(header, "warranty");
                else suggested.put(header, "custom:" + header);
            }
            return new ParsedSheet(headers, all.subList(0, Math.min(20, all.size())), all, suggested);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.badRequest("SHEET_PARSE_ERROR", "Unable to parse spreadsheet.");
        }
    }

    private record ParsedSheet(List<String> headers, List<Map<String, String>> preview, List<Map<String, String>> allRows, Map<String, String> suggested) {}
}
