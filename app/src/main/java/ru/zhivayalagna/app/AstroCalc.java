package ru.zhivayalagna.app;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class AstroCalc {
    static final String[] NAMES = {"Ашвини","Бхарани","Криттика","Рохини","Мригашира","Ардра","Пунарвасу","Пушья","Ашлеша","Магха","Пурва-Пхалгуни","Уттара-Пхалгуни","Хаста","Читра","Свати","Вишакха","Анурадха","Джйештха","Мула","Пурва-Ашадха","Уттара-Ашадха","Шравана","Дхаништха","Шатабхиша","Пурва-Бхадрапада","Уттара-Бхадрапада","Ревати"};
    static final String[] NAK_LORDS = {"Кету","Венера","Солнце","Луна","Марс","Раху","Юпитер","Сатурн","Меркурий","Кету","Венера","Солнце","Луна","Марс","Раху","Юпитер","Сатурн","Меркурий","Кету","Венера","Солнце","Луна","Марс","Раху","Юпитер","Сатурн","Меркурий"};
    static final String[] SIGNS = {"Овен","Телец","Близнецы","Рак","Лев","Дева","Весы","Скорпион","Стрелец","Козерог","Водолей","Рыбы"};
    static final String[] SIGN_LORDS = {"Марс","Венера","Меркурий","Луна","Солнце","Меркурий","Венера","Марс","Юпитер","Сатурн","Сатурн","Юпитер"};
    static final double NAK_SIZE = 360.0 / 27.0;

    static final class Position {
        final double longitude; final int nak, sign;
        Position(double lon) { longitude = norm(lon); nak = Math.min(26, (int)(longitude / NAK_SIZE)); sign = Math.min(11, (int)(longitude / 30.0)); }
    }
    static double norm(double x) { x %= 360.0; return x < 0 ? x + 360.0 : x; }
    static double julianDay(long millis) { return millis / 86400000.0 + 2440587.5; }

    // Lahiri/Chitrapaksha mean ayanamsha polynomial, adequate for a lightweight
    // offline app. It is not a replacement for a full Swiss-Ephemeris calculation.
    static double lahiriAyanamsa(double jd) {
        double t = (jd - 2451545.0) / 36525.0;
        return 23.85675 + 1.396042 * t + 0.000308 * t * t;
    }
    static double ascendantSidereal(long utcMillis, double latitude, double longitudeEast) {
        double jd = julianDay(utcMillis);
        double t = (jd - 2451545.0) / 36525.0;
        double gmst = 280.46061837 + 360.98564736629 * (jd - 2451545.0)
                + 0.000387933 * t * t - t * t * t / 38710000.0;
        double theta = Math.toRadians(norm(gmst + longitudeEast));
        double eps = Math.toRadians(23.439291 - 0.0130042 * t);
        double phi = Math.toRadians(Math.max(-89.9, Math.min(89.9, latitude)));
        // Ascendant ecliptic longitude from local apparent sidereal angle.
        double y = -Math.cos(theta);
        double x = Math.sin(eps) * Math.tan(phi) + Math.cos(eps) * Math.sin(theta);
        return norm(Math.toDegrees(Math.atan2(y, x)) - lahiriAyanamsa(jd));
    }
    static Position position(long utcMillis, double lat, double lon) { return new Position(ascendantSidereal(utcMillis, lat, lon)); }

    static long nextBoundary(long now, double lat, double lon) {
        Position p = position(now, lat, lon);
        long lo = now, hi = now + 30_000L;
        int steps = 0;
        while (steps++ < 360 && same(p, position(hi, lat, lon))) { lo = hi; hi += 30_000L; }
        if (steps >= 360) return now + 60_000L;
        while (hi - lo > 250L) {
            long mid = lo + (hi - lo) / 2;
            if (same(p, position(mid, lat, lon))) lo = mid; else hi = mid;
        }
        return hi;
    }
    private static boolean same(Position a, Position b) { return a.nak == b.nak && a.sign == b.sign; }
    static String time(long millis) { return new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(millis)); }
    static String dateTime(long millis) { return new SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()).format(new Date(millis)); }
}
