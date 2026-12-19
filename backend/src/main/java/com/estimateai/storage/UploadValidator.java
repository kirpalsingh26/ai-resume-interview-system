package com.estimateai.storage;

import com.estimateai.common.exception.ApiException;
import org.apache.tika.Tika;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Set;

@Component
public class UploadValidator {

    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final Set<String> EXTENSIONS = Set.of("pdf", "xlsx", "xls", "csv", "jpg", "jpeg", "png", "docx");
    private final Tika tika = new Tika();

    public ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("FILE_REQUIRED", "A file is required.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException("FILE_TOO_LARGE", "Maximum file size is 25MB.", 413);
        }
        String original = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
        if (original.contains("..") || original.contains("/") || original.contains("\\")) {
            throw ApiException.badRequest("INVALID_FILENAME", "The file name is not allowed.");
        }
        String ext = extension(original);
        if (!EXTENSIONS.contains(ext)) {
            throw ApiException.badRequest("UNSUPPORTED_FORMAT", "Supported files: PDF, XLSX, XLS, CSV, JPG, PNG, DOCX.");
        }
        try {
            byte[] bytes = file.getBytes();
            String detected = tika.detect(bytes, original).toLowerCase(Locale.ROOT);
            if (detected.contains("executable") || detected.contains("javascript") || detected.contains("x-msdownload")) {
                throw ApiException.badRequest("MALICIOUS_FILE", "This file type is not allowed.");
            }
            if (!mimeMatches(ext, detected)) {
                throw ApiException.badRequest("MIME_MISMATCH", "File content does not match its extension.");
            }
            return new ValidatedFile(original, ext, detected, bytes);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.badRequest("FILE_READ_ERROR", "Unable to read the uploaded file.");
        }
    }

    private static boolean mimeMatches(String ext, String mime) {
        return switch (ext) {
            case "pdf" -> mime.contains("pdf");
            case "xlsx" -> mime.contains("spreadsheet") || mime.contains("zip") || mime.contains("excel");
            case "xls" -> mime.contains("excel") || mime.contains("ms-excel") || mime.contains("ole");
            case "csv" -> mime.contains("csv") || mime.contains("text") || mime.contains("excel");
            case "jpg", "jpeg" -> mime.contains("jpeg") || mime.contains("jpg");
            case "png" -> mime.contains("png");
            case "docx" -> mime.contains("word") || mime.contains("zip") || mime.contains("officedocument");
            default -> false;
        };
    }

    private static String extension(String name) {
        int i = name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    public record ValidatedFile(String originalFilename, String extension, String contentType, byte[] bytes) {}
}
