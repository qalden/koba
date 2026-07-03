package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public class TransactionTypeTest {

    @Test
    public void allEnumValuesHaveCodes() {
        for (TransactionType type : TransactionType.values()) {
            assertNotNull(type.getCode());
            assertFalse(type.getCode().isEmpty());
        }
    }

    @Test
    public void transactionTypeCodesAreCorrect() {
        assertEquals("contribution", TransactionType.CONTRIBUTION.getCode());
        assertEquals("loan_disbursement", TransactionType.LOAN_DISBURSEMENT.getCode());
        assertEquals("loan_repayment", TransactionType.LOAN_REPAYMENT.getCode());
        assertEquals("interest_accrual", TransactionType.INTEREST_ACCRUAL.getCode());
        assertEquals("penalty_assessment", TransactionType.PENALTY_ASSESSMENT.getCode());
    }

    @Test
    public void transactionTypeEnumHasFiveValues() {
        assertEquals(5, TransactionType.values().length);
    }
}
