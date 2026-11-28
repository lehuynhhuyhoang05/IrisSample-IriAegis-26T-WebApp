package vn.iriaegis.attendance;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QrTotpTest {
    @Test
    void rotatesEvery20SecondsAndAcceptsAdjacentWindowOnly() {
        String secret = QrTotp.newSecretHex();
        assertThat(secret).hasSize(64);

        long t0 = 1_760_000_000L;
        String c0 = QrTotp.codeFor(secret, t0);
        String c1 = QrTotp.codeFor(secret, t0 + 20);
        String c2 = QrTotp.codeFor(secret, t0 + 40);

        assertThat(c0).matches("\\d{6}");
        assertThat(c1).matches("\\d{6}");
        assertThat(QrTotp.verify(secret, c0, t0)).isTrue();
        assertThat(QrTotp.verify(secret, c0, t0 + 20)).isTrue();   // -1 window grace
        assertThat(QrTotp.verify(secret, c0, t0 + 40)).isFalse();  // expired (>40s)
        assertThat(QrTotp.verify(secret, c2, t0 + 40)).isTrue();
        assertThat(QrTotp.verify(secret, "00000", t0)).isFalse();
        assertThat(QrTotp.secondsRemaining(t0 + 5)).isEqualTo(15);
    }
}
