package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class HomeScrollPolicyTest {
    @Test public void nextAppRowMovesAllHomeContentTogether() { assertEquals(240, HomeScrollPolicy.reveal(0, 400, 1400, 480, 640)); }
    @Test public void visibleFocusDoesNotJump() { assertEquals(240, HomeScrollPolicy.reveal(240, 400, 1400, 280, 440)); }
    @Test public void upToBannerRestoresStart() { assertEquals(0, HomeScrollPolicy.reveal(240, 400, 1400, -12, 190)); }
    @Test public void lastRowClampsToContent() { assertEquals(1000, HomeScrollPolicy.reveal(950, 400, 1400, 1280, 1420)); }
    @Test public void emptyAndUnmeasuredHomeDoesNotOverscroll() { assertEquals(0, HomeScrollPolicy.reveal(0, 400, 0, 0, 0));assertEquals(0, HomeScrollPolicy.reveal(0, 0, 0, 1, 20)); }
}
