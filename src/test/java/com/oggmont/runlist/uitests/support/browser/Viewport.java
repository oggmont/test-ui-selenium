package com.oggmont.runlist.uitests.support.browser;

/** The three layouts of UI-Test-Design.md §3. A case that names none runs at desktop size. */
public enum Viewport {
    DESKTOP(1280, 800),
    TABLET(700, 1000),
    PHONE(390, 844);

    private final int width;
    private final int height;

    Viewport(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }
}
