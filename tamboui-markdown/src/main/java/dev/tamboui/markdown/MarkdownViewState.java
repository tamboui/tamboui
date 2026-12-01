/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.markdown;

/**
 * State for a {@link MarkdownView} widget, managing scroll position and content dimensions.
 * <p>
 * During rendering, the state records the total content rows and the visible viewport
 * height, and clamps the scroll offset so callers cannot scroll past the bounds of the
 * document.
 * <p>
 * Example usage:
 * <pre>{@code
 * MarkdownViewState state = new MarkdownViewState();
 *
 * // In event handling:
 * state.scrollDown();
 * state.scrollUp();
 *
 * // In render:
 * frame.renderStatefulWidget(markdownView, area, state);
 * }</pre>
 */
public final class MarkdownViewState {

    private int offset;
    private int totalRows;
    private int viewportHeight;

    // Sticky scroll state (aligned with ListState vocabulary)
    private boolean stickyScroll;
    private boolean userScrolledAway;

    /**
     * Creates a new markdown view state with default values.
     */
    public MarkdownViewState() {
        this.offset = 0;
        this.totalRows = 0;
        this.viewportHeight = 0;
    }

    /**
     * Creates a new markdown view state with an initial scroll offset.
     *
     * @param offset the initial scroll offset (in lines)
     */
    public MarkdownViewState(int offset) {
        this.offset = Math.max(0, offset);
        this.totalRows = 0;
        this.viewportHeight = 0;
    }

    /**
     * Creates a new markdown view state with an initial scroll offset.
     *
     * @param offset the initial scroll offset (in lines)
     * @return a new markdown view state
     */
    public static MarkdownViewState of(int offset) {
        return new MarkdownViewState(offset);
    }

    /**
     * Returns the current scroll offset (number of lines scrolled from top).
     *
     * @return the scroll offset
     */
    public int offset() {
        return offset;
    }

    /**
     * Returns the current scroll offset (alias for {@link #offset()}).
     *
     * @return the scroll offset
     */
    public int scroll() {
        return offset;
    }

    /**
     * Sets the scroll offset directly.
     *
     * @param offset the scroll offset
     */
    public void setOffset(int offset) {
        this.offset = Math.max(0, offset);
        this.userScrolledAway = true;
        clampOffset();
    }

    /**
     * Sets the scroll offset (alias for {@link #setOffset(int)}).
     *
     * @param scroll the scroll offset
     */
    public void setScroll(int scroll) {
        setOffset(scroll);
    }

    /**
     * Sets the scroll offset fluently.
     *
     * @param offset the scroll offset
     * @return this state
     */
    public MarkdownViewState withOffset(int offset) {
        setOffset(offset);
        return this;
    }

    /**
     * Returns the total content rows computed during the last render.
     *
     * @return total content rows
     */
    public int totalRows() {
        return totalRows;
    }

    /**
     * Returns the viewport height (visible content rows) from the last render.
     *
     * @return viewport height
     */
    public int viewportHeight() {
        return viewportHeight;
    }

    /**
     * Returns the maximum scroll offset, based on content and viewport dimensions.
     *
     * @return maximum scroll offset
     */
    public int maxScroll() {
        return Math.max(0, totalRows - viewportHeight);
    }

    /**
     * Returns whether the content can be scrolled up further.
     *
     * @return {@code true} if {@code offset > 0}
     */
    public boolean canScrollUp() {
        return offset > 0;
    }

    /**
     * Returns whether the content can be scrolled down further.
     *
     * @return {@code true} if {@code offset < maxScroll}
     */
    public boolean canScrollDown() {
        return offset < maxScroll();
    }

    /**
     * Scrolls down by one line.
     */
    public void scrollDown() {
        scrollDown(1);
    }

    /**
     * Scrolls down by the specified number of lines.
     *
     * @param lines the number of lines to scroll
     */
    public void scrollDown(int lines) {
        if (lines < 0) {
            scrollUp(-lines);
            return;
        }
        if (lines > 0) {
            this.offset += lines;
            clampOffset();
            if (stickyScroll && maxScroll() > 0 && this.offset >= maxScroll()) {
                this.userScrolledAway = false;
            }
        }
    }

    /**
     * Scrolls up by one line.
     */
    public void scrollUp() {
        scrollUp(1);
    }

    /**
     * Scrolls up by the specified number of lines.
     *
     * @param lines the number of lines to scroll
     */
    public void scrollUp(int lines) {
        if (lines < 0) {
            scrollDown(-lines);
            return;
        }
        if (lines > 0) {
            this.offset = Math.max(0, this.offset - lines);
            this.userScrolledAway = true;
        }
    }

    /**
     * Adjusts the scroll offset by a delta (positive = down, negative = up).
     *
     * @param delta the amount to scroll
     */
    public void scrollBy(int delta) {
        if (delta > 0) {
            scrollDown(delta);
        } else if (delta < 0) {
            scrollUp(-delta);
        }
    }

    /**
     * Scrolls to the top of the content.
     */
    public void scrollToTop() {
        this.offset = 0;
        this.userScrolledAway = true;
    }

    /**
     * Scrolls to the bottom of the content and resumes sticky auto-scroll so newly
     * streamed content stays pinned to the bottom until scrolled away.
     */
    public void scrollToBottom() {
        resumeAutoScroll();
        if (totalRows > 0 && viewportHeight > 0) {
            this.offset = maxScroll();
        }
    }

    /**
     * Returns whether the user has scrolled away from the bottom (for sticky scroll).
     *
     * @return {@code true} if the user has scrolled away
     */
    public boolean isUserScrolledAway() {
        return userScrolledAway;
    }

    /**
     * Marks that the user has scrolled away from the bottom.
     */
    public void markUserScrolledAway() {
        this.userScrolledAway = true;
    }

    /**
     * Resumes auto-scrolling to the bottom (for sticky scroll).
     * <p>
     * The scroll offset will stay pinned to the bottom during subsequent renders
     * until the user scrolls away.
     */
    public void resumeAutoScroll() {
        this.stickyScroll = true;
        this.userScrolledAway = false;
    }

    /**
     * Applies sticky scroll logic, clamping the offset and keeping it pinned to the
     * bottom unless the user has scrolled away.
     *
     * @param totalRows total content rows
     * @param viewportHeight visible viewport height
     */
    public void applyStickyScroll(int totalRows, int viewportHeight) {
        this.totalRows = Math.max(0, totalRows);
        this.viewportHeight = Math.max(0, viewportHeight);
        int maxScroll = maxScroll();

        clampOffset();

        boolean atBottom = maxScroll > 0 && offset >= maxScroll;
        if (atBottom) {
            userScrolledAway = false;
        }
        if (!userScrolledAway) {
            offset = maxScroll;
        }
    }

    /**
     * Updates content dimensions and clamps or updates scroll position.
     * <p>
     * Called by {@link MarkdownView} during rendering.
     *
     * @param totalRows total content rows
     * @param viewportHeight visible viewport height
     */
    public void update(int totalRows, int viewportHeight) {
        if (stickyScroll) {
            applyStickyScroll(totalRows, viewportHeight);
        } else {
            this.totalRows = Math.max(0, totalRows);
            this.viewportHeight = Math.max(0, viewportHeight);
            clampOffset();
        }
    }

    private void clampOffset() {
        this.offset = Math.max(0, this.offset);
        if (totalRows > 0 && viewportHeight > 0) {
            this.offset = Math.min(this.offset, maxScroll());
        }
    }

    @Override
    public String toString() {
        return "MarkdownViewState{" +
            "offset=" + offset +
            ", totalRows=" + totalRows +
            ", viewportHeight=" + viewportHeight +
            ", stickyScroll=" + stickyScroll +
            ", userScrolledAway=" + userScrolledAway +
            '}';
    }
}
