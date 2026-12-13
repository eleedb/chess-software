package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.authentication.architecture.model.Token;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TokenTest {
    @Test void isValidUntilItExpires() {
        assertThat(Token.create("ana", Duration.ofMinutes(30)).isExpired()).isFalse();
        assertThat(Token.create("ana", Duration.ofMinutes(-1)).isExpired()).isTrue();
    }

    @Test void everyTokenIsDifferent() {
        assertThat(Token.create("ana", Duration.ofMinutes(30)).value())
                .isNotEqualTo(Token.create("ana", Duration.ofMinutes(30)).value());
    }
}
