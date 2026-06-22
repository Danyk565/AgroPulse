package com.agropulse.weather;

import org.springframework.stereotype.Component;

/**
 * Расчёт прихода ФАР по методике Каюмова/ФАО.
 *
 * <p>ФАР ≈ 0,5 · Rs, где Rs — суммарная коротковолновая радиация, оценённая из внеатмосферной
 * радиации Ra (по широте и дню года, FAO-56) с поправкой на облачность (тип формулы Ангстрёма).
 */
@Component
public class RadiationService {

    /** Солнечная постоянная, МДж/(м²·мин). */
    private static final double GSC = 0.0820;

    /**
     * Приход ФАР за сутки, МДж/м².
     *
     * @param latDeg     широта поля, град
     * @param dayOfYear  день года (1..365)
     * @param cloudsPct  облачность, % (может быть {@code null} — берётся 30%)
     */
    public double dailyFar(double latDeg, int dayOfYear, Integer cloudsPct) {
        double phi = Math.toRadians(latDeg);
        double dr = 1 + 0.033 * Math.cos(2 * Math.PI * dayOfYear / 365.0);
        double delta = 0.409 * Math.sin(2 * Math.PI * dayOfYear / 365.0 - 1.39);
        double x = -Math.tan(phi) * Math.tan(delta);
        x = Math.max(-1.0, Math.min(1.0, x));
        double ws = Math.acos(x);
        double ra = (24 * 60 / Math.PI) * GSC * dr
                * (ws * Math.sin(phi) * Math.sin(delta)
                + Math.cos(phi) * Math.cos(delta) * Math.sin(ws));
        double cloudFrac = cloudsPct != null ? cloudsPct / 100.0 : 0.3;
        double rs = ra * (0.25 + 0.5 * (1 - cloudFrac));
        return Math.max(0, 0.5 * rs);
    }
}
