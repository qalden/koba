package tz.co.kobatrust.importer;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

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
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet("Transactions");
            if (sheet == null) {
                throw new IllegalArgumentException("Sheet 'Transactions' not found");
            }

            int rowCount = 0;
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // Skip header

                // Parse row cells
                String memberId = row.getCell(0).getStringCellValue();
                String type = row.getCell(1).getStringCellValue();
                double amount = row.getCell(2).getNumericCellValue();
                String date = row.getCell(3).getStringCellValue();

                // Import to DB
                importTransaction(memberId, type, amount, date);
                rowCount++;
            }

            logger.info("Imported {} transactions", rowCount);
        }
    }

    private void importTransaction(String memberId, String type, double amount, String date) throws Exception {
        // Placeholder; will be implemented in next task
        logger.debug("Transaction: member={}, type={}, amount={}, date={}", memberId, type, amount, date);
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
