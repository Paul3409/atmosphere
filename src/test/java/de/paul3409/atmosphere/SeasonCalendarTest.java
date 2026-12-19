package de.paul3409.atmosphere;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SeasonCalendarTest {
    @Test
    void defaultYearHasFourTwelveDaySeasonsAndThreeFourDayPhases() {
        SeasonCalendar calendar = new SeasonCalendar(48);
        assertEquals(SeasonCalendar.Season.SPRING, calendar.date(0).season());
        assertEquals(SeasonCalendar.Phase.EARLY, calendar.date(0).phase());
        assertEquals(SeasonCalendar.Phase.MID, calendar.date(4).phase());
        assertEquals(SeasonCalendar.Phase.LATE, calendar.date(8).phase());
        assertEquals(SeasonCalendar.Season.SUMMER, calendar.date(12).season());
        assertEquals(SeasonCalendar.Season.AUTUMN, calendar.date(24).season());
        assertEquals(SeasonCalendar.Season.WINTER, calendar.date(36).season());
    }

    @Test
    void supportsAllPlannedYearLengthPresets() {
        for (int days : new int[] {24, 48, 72, 96}) {
            SeasonCalendar calendar = new SeasonCalendar(days);
            assertEquals(days, calendar.daysPerYear());
            assertEquals(SeasonCalendar.Season.SPRING, calendar.date(0).season());
            assertEquals(SeasonCalendar.Season.SUMMER, calendar.date(days / 4L).season());
            assertEquals(SeasonCalendar.Season.AUTUMN, calendar.date(days / 2L).season());
            assertEquals(SeasonCalendar.Season.WINTER, calendar.date(3L * days / 4L).season());
        }
    }

    @Test
    void wrapsAcrossYearBoundariesIncludingNegativeDays() {
        SeasonCalendar calendar = new SeasonCalendar(48);
        assertEquals(calendar.date(0), calendar.date(48));
        assertEquals(calendar.date(47), calendar.date(-1));
    }

    @Test
    void customYearMustHaveFourEqualSeasons() {
        assertDoesNotThrow(() -> new SeasonCalendar(120));
        assertThrows(IllegalArgumentException.class, () -> new SeasonCalendar(0));
        assertThrows(IllegalArgumentException.class, () -> new SeasonCalendar(50));
        assertThrows(IllegalArgumentException.class, () -> new SeasonCalendar(4_004));
    }

    @Test
    void changingYearLengthPreservesFractionalSeasonProgress() {
        SeasonCalendar oldCalendar = new SeasonCalendar(48);
        SeasonCalendar newCalendar = new SeasonCalendar(96);
        long worldDay = 17;
        double oldProgress = (double) oldCalendar.date(worldDay).dayOfYear() / 48.0;
        long shiftedDay = Math.round(oldProgress * 96.0);
        assertEquals(shiftedDay, newCalendar.date(shiftedDay).dayOfYear());
        assertEquals(SeasonCalendar.Season.SUMMER, newCalendar.date(shiftedDay).season());
    }

    @Test
    void seasonalPhaseTemperatureOffsetVariesWithinEachSeason() {
        SeasonCalendar calendar = new SeasonCalendar(48);
        assertNotEquals(calendar.seasonalPhaseTemperatureOffset(0),
            calendar.seasonalPhaseTemperatureOffset(8), 0.05);
        assertNotEquals(calendar.seasonalPhaseTemperatureOffset(12),
            calendar.seasonalPhaseTemperatureOffset(20), 0.05);
        assertNotEquals(calendar.seasonalPhaseTemperatureOffset(36),
            calendar.seasonalPhaseTemperatureOffset(44), 0.05);
    }

    @Test
    void annualTemperatureCurveIsSmoothAndSeasonallyCorrect() {
        SeasonCalendar calendar = new SeasonCalendar(48);
        assertTrue(calendar.seasonalTemperatureOffset(18)
            > calendar.seasonalTemperatureOffset(42));
        double beforeWrap = calendar.seasonalTemperatureOffset(47);
        double afterWrap = calendar.seasonalTemperatureOffset(48);
        assertTrue(Math.abs(afterWrap - beforeWrap) < 2.0);
    }
    @Test
    void combinedSeasonalTemperatureCurveHasNoLargeDailyJumps() {
        for (int yearLength : new int[] {24, 48, 72, 96, 120, 4000}) {
            SeasonCalendar calendar = new SeasonCalendar(yearLength);
            for (int day = 0; day < yearLength; day++) {
                double today = calendar.seasonalTemperatureOffset(day)
                    + calendar.seasonalPhaseTemperatureOffset(day);
                double tomorrow = calendar.seasonalTemperatureOffset(day + 1L)
                    + calendar.seasonalPhaseTemperatureOffset(day + 1L);
                assertTrue(Math.abs(tomorrow - today) < 5.0,
                    "Unexpected seasonal temperature jump for year length " + yearLength
                        + " at day " + day);
            }
        }
    }

    @Test
    void phaseCurveIsContinuousAcrossYearBoundary() {
        SeasonCalendar calendar = new SeasonCalendar(48);
        double lastDay = calendar.seasonalPhaseTemperatureOffset(47);
        double firstDay = calendar.seasonalPhaseTemperatureOffset(48);
        assertTrue(Math.abs(firstDay - lastDay) < 0.5);
    }

}
