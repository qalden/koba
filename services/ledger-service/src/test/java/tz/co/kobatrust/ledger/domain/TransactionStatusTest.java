package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;

public class TransactionStatusTest {

    @Test
    public void allStatusValuesHaveCodes() {
        for (TransactionStatus status : TransactionStatus.values()) {
            assertNotNull(status.getCode());
            assertFalse(status.getCode().isEmpty());
        }
    }

    @Test
    public void transactionStatusCodesAreCorrect() {
        assertEquals("recorded", TransactionStatus.RECORDED.getCode());
        assertEquals("settled", TransactionStatus.SETTLED.getCode());
        assertEquals("reversed", TransactionStatus.REVERSED.getCode());
    }

    @Test
    public void transactionStatusEnumHasThreeValues() {
        assertEquals(3, TransactionStatus.values().length);
    }
}
