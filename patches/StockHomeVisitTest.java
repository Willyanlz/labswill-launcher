package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Deliberate stock-home visit (Control Center tile): while the visit window is open, the
 * window-event redirect stands down so the stock home stays on screen. The visit ends when
 * the user asks to come back — a Home key press where the firmware delivers it, or a repeated
 * stock-home window event while the stock home is already in front (Fire OS does not deliver
 * the Home key, confirmed on device). Arrival duplicates inside the dwell are not that ask,
 * and returning from an app opened during the visit is not either.
 */
public class StockHomeVisitTest {

    private static final long T0 = 100_000L;
    private static final long UNTIL = T0 + HomeKeyService.STOCK_HOME_VISIT_MS;

    @Test public void noVisitArmedRedirects() {
        assertFalse(HomeKeyService.stockHomeVisitActive(T0, 0L));
        assertEquals(HomeKeyService.VISIT_REDIRECT,
                HomeKeyService.stockHomeVisitOnWindow(T0, 0L, 0L));
    }

    @Test public void insideTheVisitWindowStandsDown() {
        assertTrue(HomeKeyService.stockHomeVisitActive(T0, UNTIL));
        assertTrue(HomeKeyService.stockHomeVisitActive(UNTIL - 1L, UNTIL));
    }

    @Test public void expiredVisitRedirectsAgain() {
        assertFalse(HomeKeyService.stockHomeVisitActive(UNTIL, UNTIL));
        assertFalse(HomeKeyService.stockHomeVisitActive(UNTIL + 60_000L, UNTIL));
        assertEquals(HomeKeyService.VISIT_REDIRECT,
                HomeKeyService.stockHomeVisitOnWindow(UNTIL + 60_000L, UNTIL, T0));
    }

    @Test public void arrivalStandsDown() {
        assertEquals(HomeKeyService.VISIT_SUPPRESS_ARRIVE,
                HomeKeyService.stockHomeVisitOnWindow(T0, UNTIL, 0L));
    }

    @Test public void arrivalDuplicatesInsideDwellStandDown() {
        assertEquals(HomeKeyService.VISIT_SUPPRESS_DWELL,
                HomeKeyService.stockHomeVisitOnWindow(
                        T0 + HomeKeyService.STOCK_HOME_VISIT_DWELL_MS - 1L, UNTIL, T0));
    }

    @Test public void repeatWhileInFrontIsTheHomePress() {
        assertEquals(HomeKeyService.VISIT_END_REDIRECT,
                HomeKeyService.stockHomeVisitOnWindow(
                        T0 + HomeKeyService.STOCK_HOME_VISIT_DWELL_MS, UNTIL, T0));
        assertEquals(HomeKeyService.VISIT_END_REDIRECT,
                HomeKeyService.stockHomeVisitOnWindow(T0 + 10 * 60_000L, UNTIL, T0));
    }

    @Test public void returnFromAnAppIsAnArrivalNotAHomePress() {
        // Away in an app opened during the visit: inFrontSince was reset to 0, so the stock
        // home coming back (Back key) stands down again instead of ending the visit.
        assertEquals(HomeKeyService.VISIT_SUPPRESS_ARRIVE,
                HomeKeyService.stockHomeVisitOnWindow(T0 + 10 * 60_000L, UNTIL, 0L));
    }
}
