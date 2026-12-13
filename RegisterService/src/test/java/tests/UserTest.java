package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.architecture.model.User;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {
    @Test void rejectsInvalidEmails() {
        assertThat(User.isValidEmail("ana@example.com")).isTrue();
        assertThat(User.isValidEmail("ana.example.com")).isFalse();
        assertThat(User.isValidEmail("ana@example")).isFalse();
    }

    @Test void rejectsInvalidUsernames() {
        assertThat(User.isValidUsername("ana_99")).isTrue();
        assertThat(User.isValidUsername("an")).isFalse();
        assertThat(User.isValidUsername("ana maria")).isFalse();
    }
}
