package de.paul3409.atmosphere;

/**
 * Calendar for the mod's four-season year. Each season is split into three balanced phases.
 * Year lengths must divide evenly into four seasons; phase boundaries distribute remainder days.
 */
public final class SeasonCalendar {
    public static final int DEFAULT_DAYS_PER_YEAR = 48;
    public static final int MIN_DAYS_PER_YEAR = 4;
    public static final int MAX_DAYS_PER_YEAR = 4_000;

    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }
    public enum Phase { EARLY, MID, LATE }

    public record Date(Season season, Phase phase, int dayOfYear, int dayOfSeason,
            int daysPerYear, int dayInPhase) { }

    private final int daysPerYear;
    private final int daysPerSeason;

    public SeasonCalendar(int daysPerYear) {
        if (daysPerYear < MIN_DAYS_PER_YEAR || daysPerYear > MAX_DAYS_PER_YEAR
                || daysPerYear % 4 != 0) {
            throw new IllegalArgumentException("Year length must be a multiple of four between "
                + MIN_DAYS_PER_YEAR + " and " + MAX_DAYS_PER_YEAR + " days");
        }
        this.daysPerYear = daysPerYear;
        this.daysPerSeason = daysPerYear / 4;
    }

    public int daysPerYear() { return daysPerYear; }

    public static boolean isValidYearLength(int days) {
        return days >= MIN_DAYS_PER_YEAR && days <= MAX_DAYS_PER_YEAR && days % 4 == 0;
    }

    /** Maps any signed world day to a stable season and phase. */
    public Date date(long worldDay) {
        int dayOfYear = (int) Math.floorMod(worldDay, (long) daysPerYear);
        int seasonIndex = dayOfYear / daysPerSeason;
        int dayOfSeason = dayOfYear % daysPerSeason;
        int phaseIndex = Math.min(2, dayOfSeason * 3 / daysPerSeason);
        Season season = Season.values()[seasonIndex];
        Phase phase = Phase.values()[phaseIndex];
        int phaseStart = phaseIndex * daysPerSeason / 3;
        return new Date(season, phase, dayOfYear, dayOfSeason, daysPerYear,
            dayOfSeason - phaseStart);
    }

    /**
     * Smooth intra-year progression that subtly shapes early, middle and late
     * seasonal phases without introducing jumps at season or year boundaries.
     */
    public double seasonalPhaseTemperatureOffset(long worldDay) {
        double phase = (double) Math.floorMod(worldDay, (long) daysPerYear) / daysPerYear;
        return 1.2 * Math.sin(2.0 * Math.PI * phase)
            + 0.35 * Math.sin(4.0 * Math.PI * phase - Math.PI / 2.0);
    }

    /**
     * Smooth annual temperature curve: warmest around midsummer and coldest
     * around midwinter. The curve has no discontinuity at the year boundary.
     */
    public double seasonalTemperatureOffset(long worldDay) {
        double phase = (double) Math.floorMod(worldDay, (long) daysPerYear) / daysPerYear;
        return 12.0 * Math.cos(2.0 * Math.PI * (phase - 0.375));
    }
}
