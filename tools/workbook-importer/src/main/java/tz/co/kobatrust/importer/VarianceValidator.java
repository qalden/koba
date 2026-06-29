package tz.co.kobatrust.importer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class VarianceValidator {
    private static final Logger logger = LoggerFactory.getLogger(VarianceValidator.class);

    /**
     * Compute variance as: book_balance - m_koba_balance
     * Negative variance means book is short (under-recorded funds)
     * Positive variance means book is over (over-recorded funds)
     */
    public BigDecimal computeVariance(BigDecimal bookBalance, BigDecimal mKobaBalance) {
        return bookBalance.subtract(mKobaBalance);
    }

    /**
     * Generate variance report: sum all transactions from raw.transactions,
     * compute variance against external M-Koba balance, and insert into raw.variance_report
     */
    public void generateVarianceReport(Connection conn, BigDecimal mKobaBalance) throws Exception {
        // Query book balance from raw.transactions (sum of all amounts)
        String bookQuery = "SELECT COALESCE(SUM(amount), 0) AS book_balance FROM raw.transactions";

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(bookQuery)) {

            if (rs.next()) {
                BigDecimal bookBalance = rs.getBigDecimal("book_balance");
                BigDecimal variance = computeVariance(bookBalance, mKobaBalance);

                // Insert variance report
                String insertSql = "INSERT INTO raw.variance_report (book_balance, m_koba_balance, variance) VALUES (?, ?, ?)";

                try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                    insertStmt.setBigDecimal(1, bookBalance);
                    insertStmt.setBigDecimal(2, mKobaBalance);
                    insertStmt.setBigDecimal(3, variance);
                    insertStmt.executeUpdate();
                }

                logger.info("Variance report generated: book={}, m_koba={}, variance={}",
                    bookBalance, mKobaBalance, variance);
            }
        } catch (Exception e) {
            logger.error("Failed to generate variance report", e);
            throw e;
        }
    }

    /**
     * Surface discrepancies: unattributed penalties, negative running balance
     */
    public void reportDiscrepancies(Connection conn) throws Exception {
        try (Statement stmt = conn.createStatement()) {

            // Check for unattributed penalties
            try (ResultSet rs = stmt.executeQuery(
                "SELECT COUNT(*) as unattributed_count FROM raw.transactions WHERE transaction_type='PENALTY' AND member_id IS NULL")) {
                if (rs.next()) {
                    int count = rs.getInt("unattributed_count");
                    if (count > 0) {
                        logger.warn("Discrepancy: {} penalties not attributed to member", count);
                    }
                }
            }

            // Check for negative running balance (running sum goes below 0)
            try (ResultSet rs = stmt.executeQuery(
                "SELECT posted_date, SUM(amount) OVER (ORDER BY posted_date ASC) as running_balance FROM raw.transactions ORDER BY running_balance ASC LIMIT 1")) {
                if (rs.next()) {
                    BigDecimal runningBalance = rs.getBigDecimal("running_balance");
                    if (runningBalance != null && runningBalance.compareTo(BigDecimal.ZERO) < 0) {
                        logger.warn("Discrepancy: Negative running balance detected at {}: {}",
                            rs.getDate("posted_date"), runningBalance);
                    }
                }
            }

        } catch (Exception e) {
            logger.error("Failed to report discrepancies", e);
            throw e;
        }
    }
}
