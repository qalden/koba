package tz.co.kobatrust.importer;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class WorkbookImporter {
    private static final Logger logger = LoggerFactory.getLogger(WorkbookImporter.class);

    private String dbUrl;
    private String dbUser;
    private String dbPassword;
    private File workbookFile;

    public WorkbookImporter(String dbUrl, String dbUser, String dbPassword, File workbookFile) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.workbookFile = workbookFile;
    }

    public void importRawTransactions() throws Exception {
        logger.info("Starting workbook import: {}", workbookFile.getAbsolutePath());

        try (FileInputStream fis = new FileInputStream(workbookFile);
             Workbook workbook = WorkbookFactory.create(fis)) {

            Sheet sheet = workbook.getSheet("Transactions");
            if (sheet == null) {
                throw new IllegalArgumentException("Sheet 'Transactions' not found in workbook");
            }

            int rowCount = 0;
            // Skip header row (row 0)
            for (int rowNum = 1; rowNum <= sheet.getLastRowNum(); rowNum++) {
                Row row = sheet.getRow(rowNum);
                if (row == null) {
                    logger.debug("Skipping null row {}", rowNum);
                    continue;
                }

                try {
                    String memberId = getCellStringValue(row, 0);
                    String type = getCellStringValue(row, 1);
                    double amount = getCellNumericValue(row, 2);
                    String dateStr = getCellStringValue(row, 3);

                    if (memberId == null || memberId.trim().isEmpty() || type == null || type.trim().isEmpty()) {
                        logger.warn("Skipping row {} - missing required fields (memberId or type)", rowNum);
                        continue;
                    }

                    importTransaction(memberId.trim(), type.trim(), amount, dateStr);
                    rowCount++;
                    logger.debug("Imported transaction for member {} at row {}", memberId, rowNum);

                } catch (DateTimeParseException e) {
                    logger.error("Error parsing date in row {}: {}", rowNum, e.getMessage());
                    throw new Exception("Invalid date format in row " + rowNum + ": " + e.getMessage(), e);
                } catch (Exception e) {
                    logger.error("Error processing row {}: {}", rowNum, e.getMessage(), e);
                    throw e;
                }
            }

            logger.info("Successfully imported {} transactions", rowCount);
        }
    }

    private String getCellStringValue(Row row, int colIndex) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            return null;
        }

        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue();
        } else if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf((long) cell.getNumericCellValue());
        }
        return null;
    }

    private double getCellNumericValue(Row row, int colIndex) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            return 0.0;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return cell.getNumericCellValue();
        }
        return 0.0;
    }

    private void importTransaction(String memberId, String type, double amount, String dateStr) throws Exception {
        String sql = "INSERT INTO raw.transactions (member_id, transaction_type, amount, posted_date) VALUES (?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, memberId);
            stmt.setString(2, type);
            stmt.setDouble(3, amount);

            // Parse date - support multiple formats
            LocalDate date = parseDate(dateStr);
            stmt.setDate(4, Date.valueOf(date));

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                logger.info("Inserted transaction for member {} (type={}, amount={})", memberId, type, amount);
            }

        } catch (SQLException e) {
            logger.error("Database error inserting transaction: {}", e.getMessage(), e);
            throw new Exception("Failed to insert transaction: " + e.getMessage(), e);
        }
    }

    private LocalDate parseDate(String dateStr) throws DateTimeParseException {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new DateTimeParseException("Date string is null or empty", "", 0);
        }

        dateStr = dateStr.trim();

        // Try common formats
        String[] formats = {
            "yyyy-MM-dd",
            "dd/MM/yyyy",
            "MM/dd/yyyy",
            "yyyy/MM/dd"
        };

        for (String format : formats) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
                return LocalDate.parse(dateStr, formatter);
            } catch (DateTimeParseException e) {
                // Continue to next format
            }
        }

        throw new DateTimeParseException("Unable to parse date with any supported format", dateStr, 0);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            System.err.println("Usage: WorkbookImporter <dbUrl> <dbUser> <dbPassword> <workbookFile>");
            System.exit(1);
        }

        WorkbookImporter importer = new WorkbookImporter(args[0], args[1], args[2], new File(args[3]));
        importer.importRawTransactions();
    }
}
