package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.authentication.architecture.model.PasswordPolicy;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {
    @Test void acceptsLettersAndNumbersFromEightCharacters() {
        assertThat(PasswordPolicy.isValid("clave123")).isTrue();
    }

    @Test void rejectsShortPasswords() {
        assertThat(PasswordPolicy.isValid("clave12")).isFalse();
    }

    @Test void rejectsPasswordsWithoutLettersOrWithoutNumbers() {
        assertThat(PasswordPolicy.isValid("12345678")).isFalse();
        assertThat(PasswordPolicy.isValid("solamenteletras")).isFalse();
    }
}
