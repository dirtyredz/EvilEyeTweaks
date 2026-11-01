package io.github.dirtyredz.evileyetweaks.food;

/**
 * The food values vanilla does not keep in sync on the client.
 *
 * @param saturation current saturation level
 * @param exhaustion current exhaustion level (0 to 4; a point of saturation or hunger is spent at 4)
 */
public record FoodSnapshot(float saturation, float exhaustion) {
    /** Exhaustion moves continuously; smaller steps are invisible on an 81-pixel bar. */
    public static final float EXHAUSTION_STEP = 0.01F;

    /** Whether {@code next} should be sent to a client that last received {@code last} ({@code null}: nothing yet). */
    public static boolean worthSending(FoodSnapshot last, FoodSnapshot next) {
        return last == null
                || Float.compare(last.saturation, next.saturation) != 0
                || Math.abs(last.exhaustion - next.exhaustion) >= EXHAUSTION_STEP;
    }
}
