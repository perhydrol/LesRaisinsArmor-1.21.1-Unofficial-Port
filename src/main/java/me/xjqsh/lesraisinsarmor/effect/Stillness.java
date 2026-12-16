package me.xjqsh.lesraisinsarmor.effect;

/**
 * Non-persistent stillness tracker payload. It lives in the effect model layer with no runtime
 * rule imports so attachment registration can reference it without depending on equipment runtime
 * classes. {@link #NONE} is the sentinel for an absent timer.
 */
public record Stillness(int sinceTick, double x, double z, boolean crouching, boolean sprinting,
        boolean onGround, boolean swimming, boolean fallFlying) {
    public static final Stillness NONE = new Stillness(Integer.MAX_VALUE, 0.0D, 0.0D,
            false, false, false, false, false);
}
