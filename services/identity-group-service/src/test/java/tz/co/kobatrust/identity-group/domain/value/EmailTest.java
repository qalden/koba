package tz.co.kobatrust.identity_group.domain.value;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.assertj.core.api.Assertions.*;

@DisplayName("Email Value Object Tests")
class EmailTest {
    @Test
    void testCreateValidEmail() {
        Email email = Email.of("user@example.com");
        assertThat(email).isNotNull();
        assertThat(email.getValue()).isEqualTo("user@example.com");
    }

    @Test
    void testNormalizesToLowercase() {
        Email email = Email.of("User@Example.COM");
        assertThat(email.getValue()).isEqualTo("user@example.com");
    }

    @Test
    void testRejectInvalidFormat() {
        assertThatThrownBy(() -> Email.of("invalid-email"))
            .isInstanceOf(InvalidEmailException.class);
    }

    @Test
    void testRejectEmptyEmail() {
        assertThatThrownBy(() -> Email.of(""))
            .isInstanceOf(InvalidEmailException.class);
    }

    @Test
    void testRejectNullEmail() {
        assertThatThrownBy(() -> Email.of(null))
            .isInstanceOf(InvalidEmailException.class);
    }

    @Test
    void testAcceptPlusAddressing() {
        Email email = Email.of("user+tag@example.com");
        assertThat(email.getValue()).isEqualTo("user+tag@example.com");
    }

    @Test
    void testEquality() {
        Email email1 = Email.of("user@example.com");
        Email email2 = Email.of("User@Example.COM");
        assertThat(email1).isEqualTo(email2);
    }
}
