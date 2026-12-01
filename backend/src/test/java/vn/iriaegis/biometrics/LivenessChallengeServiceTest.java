package vn.iriaegis.biometrics;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import vn.iriaegis.web.ApiError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LivenessChallengeServiceTest {
    private static final SecretKeySpec TEST_KEY = new SecretKeySpec(new byte[32], "HmacSHA256");

    @Test
    void allowsMissingChallengeWhenStrictModeDisabledAndRejectsWhenEnabled() {
        var permissive = new LivenessChallengeService(null, TEST_KEY, null, false);
        assertThat(permissive.verifyAndConsume(null, null, null, null)).isFalse();

        var strict = new LivenessChallengeService(null, TEST_KEY, null, true);
        assertThatThrownBy(() -> strict.verifyAndConsume(null, null, null, null))
                .isInstanceOf(ApiError.class)
                .satisfies(ex -> {
                    var err = (ApiError) ex;
                    assertThat(err.status()).isEqualTo(422);
                    assertThat(err.code()).isEqualTo("LIVENESS_CHALLENGE_REQUIRED");
                });
    }
}
