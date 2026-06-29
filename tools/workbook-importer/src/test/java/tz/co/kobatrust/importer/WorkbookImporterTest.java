package tz.co.kobatrust.importer;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class WorkbookImporterTest {

    private static final String H2_DB_URL = "jdbc:h2:mem:test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
    private static final String H2_USER = "sa";
    private static final String H2_PASSWORD = "";

    @BeforeEach
    void setupDatabase() throws Exception {
        // Initialize H2 in-memory database with PostgreSQL compatibility mode
        try (Connection conn = DriverManager.getConnection(H2_DB_URL, H2_USER, H2_PASSWORD);
             Statement stmt = conn.createStatement()) {

            // Create raw schema
            stmt.execute("CREATE SCHEMA IF NOT EXISTS raw");

            // Create transactions table (H2 in PostgreSQL compatibility mode)
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS raw.transactions (
                    id SERIAL PRIMARY KEY,
                    member_id VARCHAR(255),
                    transaction_type VARCHAR(50),
                    amount DECIMAL(15,2),
                    posted_date DATE,
                    reference_note VARCHAR(500),
                    imported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);

            stmt.execute("DELETE FROM raw.transactions");
        }
    }

    @Test
    void testImportRawTransactions_Success() throws Exception {
        // Create sample Excel file
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Transactions");

        // Write header
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Member ID");
        headerRow.createCell(1).setCellValue("Type");
        headerRow.createCell(2).setCellValue("Amount");
        headerRow.createCell(3).setCellValue("Date");

        // Write sample data row 1
        Row dataRow1 = sheet.createRow(1);
        dataRow1.createCell(0).setCellValue("M001");
        dataRow1.createCell(1).setCellValue("CONTRIBUTION");
        dataRow1.createCell(2).setCellValue(50000.00);
        dataRow1.createCell(3).setCellValue("2026-06-01");

        // Write sample data row 2
        Row dataRow2 = sheet.createRow(2);
        dataRow2.createCell(0).setCellValue("M002");
        dataRow2.createCell(1).setCellValue("LOAN_DISBURSEMENT");
        dataRow2.createCell(2).setCellValue(100000.00);
        dataRow2.createCell(3).setCellValue("2026-06-15");

        // Save to temp file
        File tempFile = File.createTempFile("test", ".xlsx");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            workbook.write(fos);
        }
        workbook.close();

        // Import
        WorkbookImporter importer = new WorkbookImporter(
                H2_DB_URL,
                H2_USER,
                H2_PASSWORD,
                tempFile
        );
        importer.importRawTransactions();

        // Verify transaction count
        try (Connection conn = DriverManager.getConnection(H2_DB_URL, H2_USER, H2_PASSWORD);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as cnt FROM raw.transactions")) {

            assertTrue(rs.next());
            assertEquals(2, rs.getInt("cnt"));

            // Verify first transaction data
            try (ResultSet rs2 = stmt.executeQuery("SELECT * FROM raw.transactions WHERE member_id='M001' ORDER BY id")) {
                assertTrue(rs2.next());
                assertEquals("CONTRIBUTION", rs2.getString("transaction_type"));
                assertEquals(50000.00, rs2.getDouble("amount"));
                assertEquals("2026-06-01", rs2.getDate("posted_date").toString());
            }

            // Verify second transaction data
            try (ResultSet rs3 = stmt.executeQuery("SELECT * FROM raw.transactions WHERE member_id='M002' ORDER BY id")) {
                assertTrue(rs3.next());
                assertEquals("LOAN_DISBURSEMENT", rs3.getString("transaction_type"));
                assertEquals(100000.00, rs3.getDouble("amount"));
                assertEquals("2026-06-15", rs3.getDate("posted_date").toString());
            }
        }

        tempFile.delete();
    }

    @Test
    void testImportRawTransactions_MissingSheet() throws Exception {
        // Create workbook without "Transactions" sheet
        Workbook workbook = new XSSFWorkbook();
        workbook.createSheet("OtherSheet");

        File tempFile = File.createTempFile("test", ".xlsx");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            workbook.write(fos);
        }
        workbook.close();

        // Import should fail
        WorkbookImporter importer = new WorkbookImporter(
                H2_DB_URL,
                H2_USER,
                H2_PASSWORD,
                tempFile
        );

        Exception exception = assertThrows(IllegalArgumentException.class, () -> importer.importRawTransactions());
        assertTrue(exception.getMessage().contains("Transactions"));

        tempFile.delete();
    }

    @Test
    void testImportRawTransactions_WithNullRows() throws Exception {
        // Create Excel with some empty rows
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Transactions");

        // Write header
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Member ID");
        headerRow.createCell(1).setCellValue("Type");
        headerRow.createCell(2).setCellValue("Amount");
        headerRow.createCell(3).setCellValue("Date");

        // Skip row 1 (null)
        // Write data row at position 2
        Row dataRow = sheet.createRow(2);
        dataRow.createCell(0).setCellValue("M003");
        dataRow.createCell(1).setCellValue("REPAYMENT");
        dataRow.createCell(2).setCellValue(25000.00);
        dataRow.createCell(3).setCellValue("2026-06-20");

        // Save to temp file
        File tempFile = File.createTempFile("test", ".xlsx");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            workbook.write(fos);
        }
        workbook.close();

        // Import
        WorkbookImporter importer = new WorkbookImporter(
                H2_DB_URL,
                H2_USER,
                H2_PASSWORD,
                tempFile
        );
        importer.importRawTransactions();

        // Verify - should only have 1 transaction from row 2
        try (Connection conn = DriverManager.getConnection(H2_DB_URL, H2_USER, H2_PASSWORD);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as cnt FROM raw.transactions WHERE member_id='M003'")) {

            assertTrue(rs.next());
            assertEquals(1, rs.getInt("cnt"));
        }

        tempFile.delete();
    }

    @Test
    void testImportRawTransactions_MultipleFormats() throws Exception {
        // Create Excel with multiple date formats
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Transactions");

        // Write header
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Member ID");
        headerRow.createCell(1).setCellValue("Type");
        headerRow.createCell(2).setCellValue("Amount");
        headerRow.createCell(3).setCellValue("Date");

        // Row with yyyy-MM-dd format
        Row dataRow1 = sheet.createRow(1);
        dataRow1.createCell(0).setCellValue("M004");
        dataRow1.createCell(1).setCellValue("CONTRIBUTION");
        dataRow1.createCell(2).setCellValue(30000.00);
        dataRow1.createCell(3).setCellValue("2026-05-10");

        // Row with dd/MM/yyyy format
        Row dataRow2 = sheet.createRow(2);
        dataRow2.createCell(0).setCellValue("M005");
        dataRow2.createCell(1).setCellValue("LOAN_DISBURSEMENT");
        dataRow2.createCell(2).setCellValue(50000.00);
        dataRow2.createCell(3).setCellValue("15/06/2026");

        // Save to temp file
        File tempFile = File.createTempFile("test", ".xlsx");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            workbook.write(fos);
        }
        workbook.close();

        // Import
        WorkbookImporter importer = new WorkbookImporter(
                H2_DB_URL,
                H2_USER,
                H2_PASSWORD,
                tempFile
        );
        importer.importRawTransactions();

        // Verify both transactions were imported
        try (Connection conn = DriverManager.getConnection(H2_DB_URL, H2_USER, H2_PASSWORD);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as cnt FROM raw.transactions WHERE member_id IN ('M004', 'M005')")) {

            assertTrue(rs.next());
            assertEquals(2, rs.getInt("cnt"));
        }

        tempFile.delete();
    }

    @Test
    void testImportRawTransactions_MissingRequiredFields() throws Exception {
        // Create Excel with a row missing memberId
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Transactions");

        // Write header
        Row headerRow = sheet.createRow(0);
        headerRow.createCell(0).setCellValue("Member ID");
        headerRow.createCell(1).setCellValue("Type");
        headerRow.createCell(2).setCellValue("Amount");
        headerRow.createCell(3).setCellValue("Date");

        // Row with missing memberId (empty)
        Row dataRow = sheet.createRow(1);
        dataRow.createCell(0).setCellValue("");
        dataRow.createCell(1).setCellValue("CONTRIBUTION");
        dataRow.createCell(2).setCellValue(50000.00);
        dataRow.createCell(3).setCellValue("2026-06-01");

        // Save to temp file
        File tempFile = File.createTempFile("test", ".xlsx");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            workbook.write(fos);
        }
        workbook.close();

        // Import - should skip the row with missing memberId
        WorkbookImporter importer = new WorkbookImporter(
                H2_DB_URL,
                H2_USER,
                H2_PASSWORD,
                tempFile
        );
        importer.importRawTransactions();

        // Verify no transactions were imported
        try (Connection conn = DriverManager.getConnection(H2_DB_URL, H2_USER, H2_PASSWORD);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as cnt FROM raw.transactions")) {

            assertTrue(rs.next());
            assertEquals(0, rs.getInt("cnt"));
        }

        tempFile.delete();
    }
}
