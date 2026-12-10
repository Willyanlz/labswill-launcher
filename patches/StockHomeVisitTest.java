package com.gathin.tvhome;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Deliberate stock-home visit (Control Center tile): while the visit window is open, the
 * window-event redirect stands down so the stock home stays on screen; the Home key path
 * is separate and always redirects back. No visit armed (0) or an expired one redirects.
 */
public class StockHomeVisitTest {

    @Test public void noVisitArmedRedirects() {
        assertFalse(HomeKeyService.stockHomeVisitActive(1_000L, 0L));
    }

    @Test public void insideTheVisitWindowStandsDown() {
        long until = 1_000L + HomeKeyService.STOCK_HOME_VISIT_MS;
        assertTrue(HomeKeyService.stockHomeVisitActive(1_000L, until));
        assertTrue(HomeKeyService.stockHomeVisitActive(until - 1L, until));
    }

    @Test public void expiredVisitRedirectsAgain() {
        long until = 1_000L + HomeKeyService.STOCK_HOME_VISIT_MS;
        assertFalse(HomeKeyService.stockHomeVisitActive(until, until));
        assertFalse(HomeKeyService.stockHomeVisitActive(until + 60_000L, until));
    }
}
