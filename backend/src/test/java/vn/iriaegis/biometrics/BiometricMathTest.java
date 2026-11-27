package vn.iriaegis.biometrics;

import org.junit.jupiter.api.Test;
import vn.iriaegis.web.ApiError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class BiometricMathTest {
    @Test
    void normalizes192dVectorsAndComputesCosineSimilarity() {
        float[] raw = new float[BiometricMath.DIMENSIONS];
        raw[0] = 3.0f;
        raw[1] = 4.0f;

        float[] unit = BiometricMath.validateAndNormalize(raw);
        assertThat(unit[0]).isCloseTo(0.6f, within(1e-6f));
        assertThat(unit[1]).isCloseTo(0.8f, within(1e-6f));
        assertThat(BiometricMath.cosineSimilarity(unit, raw)).isCloseTo(1.0, within(1e-6));

        float[] orthogonal = new float[BiometricMath.DIMENSIONS];
        orthogonal[2] = 1.0f;
        assertThat(BiometricMath.cosineSimilarity(unit, orthogonal)).isCloseTo(0.0, within(1e-6));
        assertThat(BiometricMath.toPostgresRealArray(unit)).startsWith("{0.6,0.8,0.0");
    }

    @Test
    void rejectsWrongDimensionZeroOrNonFiniteVectors() {
        assertThatThrownBy(() -> BiometricMath.validateAndNormalize(new float[128]))
                .isInstanceOf(ApiError.class);
        assertThatThrownBy(() -> BiometricMath.validateAndNormalize(new float[192]))
                .isInstanceOf(ApiError.class);
        float[] nan = new float[192];
        nan[0] = Float.NaN;
        assertThatThrownBy(() -> BiometricMath.validateAndNormalize(nan))
                .isInstanceOf(ApiError.class);
    }
}
