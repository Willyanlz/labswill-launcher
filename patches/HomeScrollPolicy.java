package com.gathin.tvhome;

/** Focus reveal geometry shared by all sections of the vertically scrolling home. */
final class HomeScrollPolicy {
    private HomeScrollPolicy() { }
    static int reveal(int scroll, int viewport, int content, int top, int bottom) {
        if (viewport <= 0) return scroll;
        int wanted = scroll;
        if (top < scroll) wanted = top;
        else if (bottom > scroll + viewport) wanted = bottom - viewport;
        return Math.max(0, Math.min(Math.max(0, content - viewport), wanted));
    }
}
