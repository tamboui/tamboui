/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.markdown;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import dev.tamboui.assertj.BufferAssertions;
import dev.tamboui.buffer.Buffer;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Modifier;
import dev.tamboui.widgets.block.Block;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarkdownViewTest {

    private static Buffer renderInto(MarkdownView view, int width, int height) {
        Rect area = new Rect(0, 0, width, height);
        Buffer buffer = Buffer.empty(area);
        view.render(area, buffer);
        return buffer;
    }

    @Test
    @DisplayName("renders an H1 heading bolded with an underline rule")
    void rendersH1Heading() {
        MarkdownView view = MarkdownView.builder().source("# Hello").build();
        Buffer buffer = renderInto(view, 20, 3);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("H");
        assertThat(buffer.get(0, 0).style().addModifiers()).contains(Modifier.BOLD);
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("═");
    }

    @Test
    @DisplayName("renders strong text as bold")
    void rendersStrong() {
        MarkdownView view = MarkdownView.builder().source("hello **world**").build();
        Buffer buffer = renderInto(view, 30, 1);

        assertThat(buffer.get(0, 0).style().addModifiers()).doesNotContain(Modifier.BOLD);
        assertThat(buffer.get(6, 0).symbol()).isEqualTo("w");
        assertThat(buffer.get(6, 0).style().addModifiers()).contains(Modifier.BOLD);
    }

    @Test
    @DisplayName("renders emphasis as italic")
    void rendersEmphasis() {
        MarkdownView view = MarkdownView.builder().source("plain *italic*").build();
        Buffer buffer = renderInto(view, 30, 1);

        assertThat(buffer.get(6, 0).symbol()).isEqualTo("i");
        assertThat(buffer.get(6, 0).style().addModifiers()).contains(Modifier.ITALIC);
    }

    @Test
    @DisplayName("renders strikethrough as crossed-out")
    void rendersStrikethrough() {
        MarkdownView view = MarkdownView.builder().source("~~gone~~").build();
        Buffer buffer = renderInto(view, 30, 1);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("g");
        assertThat(buffer.get(0, 0).style().addModifiers()).contains(Modifier.CROSSED_OUT);
    }

    @Test
    @DisplayName("renders inline code with the inline-code style")
    void rendersInlineCode() {
        MarkdownView view = MarkdownView.builder().source("see `foo` now").build();
        Buffer buffer = renderInto(view, 30, 1);

        assertThat(buffer.get(4, 0).symbol()).isEqualTo("f");
        assertThat(buffer.get(4, 0).style().addModifiers()).contains(Modifier.DIM);
    }

    @Test
    @DisplayName("renders a link with the OSC-8 hyperlink extension and underline")
    void rendersLink() {
        MarkdownView view = MarkdownView.builder()
            .source("see [docs](https://example.com) here")
            .build();
        Buffer buffer = renderInto(view, 40, 1);

        assertThat(buffer.get(4, 0).symbol()).isEqualTo("d");
        assertThat(buffer.get(4, 0).style().addModifiers()).contains(Modifier.UNDERLINED);
        assertThat(buffer.get(4, 0).style().hyperlink()).isPresent()
            .get()
            .extracting(h -> h.url())
            .isEqualTo("https://example.com");
    }

    @Test
    @DisplayName("renders a bullet list")
    void rendersBulletList() {
        MarkdownView view = MarkdownView.builder().source("- one\n- two").build();
        Buffer buffer = renderInto(view, 20, 2);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("•");
        assertThat(buffer.get(2, 0).symbol()).isEqualTo("o");
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("•");
        assertThat(buffer.get(2, 1).symbol()).isEqualTo("t");
    }

    @Test
    @DisplayName("renders an ordered list with sequential markers")
    void rendersOrderedList() {
        MarkdownView view = MarkdownView.builder().source("1. one\n2. two").build();
        Buffer buffer = renderInto(view, 20, 2);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("1");
        assertThat(buffer.get(1, 0).symbol()).isEqualTo(".");
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("2");
    }

    @Test
    @DisplayName("renders a GFM task list with check glyphs")
    void rendersTaskList() {
        MarkdownView view = MarkdownView.builder()
            .source("- [x] done\n- [ ] todo")
            .build();
        Buffer buffer = renderInto(view, 30, 2);

        // After "• ", the task marker is "[x] " or "[ ] ".
        assertThat(buffer.get(2, 0).symbol()).isEqualTo("[");
        assertThat(buffer.get(3, 0).symbol()).isEqualTo("x");
        assertThat(buffer.get(2, 1).symbol()).isEqualTo("[");
        assertThat(buffer.get(3, 1).symbol()).isEqualTo(" ");
    }

    @Test
    @DisplayName("renders a blockquote with a leading bar")
    void rendersBlockquote() {
        MarkdownView view = MarkdownView.builder().source("> quoted").build();
        Buffer buffer = renderInto(view, 20, 1);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("│");
        assertThat(buffer.get(2, 0).symbol()).isEqualTo("q");
        assertThat(buffer.get(2, 0).style().addModifiers()).contains(Modifier.DIM);
    }

    @Test
    @DisplayName("renders a fenced code block inside a blockquote, with the quote bar on its rows")
    void rendersFencedCodeBlockInBlockquote() {
        MarkdownView view = MarkdownView.builder()
            .source("> quote\n>\n> ```\n> code\n> ```")
            .build();
        Buffer buffer = renderInto(view, 16, 5);

        BufferAssertions.assertThat(buffer).hasContent(
            "│ quote         ",
            "│               ",
            "│ ╭────────────╮",
            "│ │code        │",
            "│ ╰────────────╯");
        assertThat(view.computeHeight(16)).isEqualTo(5);
    }

    @Test
    @DisplayName("renders a GFM table inside a blockquote, with the quote bar on its rows")
    void rendersTableInBlockquote() {
        MarkdownView view = MarkdownView.builder()
            .source("> | Name | Age |\n> | --- | --- |\n> | Ada | 36 |")
            .build();
        Buffer buffer = renderInto(view, 20, 2);

        assertThat(row(buffer, 0)).startsWith("│ Name").endsWith("Age");
        assertThat(row(buffer, 1)).startsWith("│ Ada").endsWith("36");
        assertThat(buffer.get(2, 0).style().addModifiers()).contains(Modifier.BOLD);
        assertThat(view.computeHeight(20)).isEqualTo(2);
    }

    @Test
    @DisplayName("renders a GFM table inside a list item, indented under the item")
    void rendersTableInListItem() {
        MarkdownView view = MarkdownView.builder()
            .source("1. Pick a size:\n\n   | Size | Stock |\n   | --- | --- |\n   | S | 3 |\n\n2. Check out")
            .build();
        Buffer buffer = renderInto(view, 30, 4);

        assertThat(row(buffer, 0)).isEqualTo("1. Pick a size:");
        assertThat(row(buffer, 1)).startsWith("   Size").endsWith("Stock");
        assertThat(row(buffer, 2)).startsWith("   S ").endsWith("3");
        assertThat(row(buffer, 3)).isEqualTo("2. Check out");
    }

    @Test
    @DisplayName("renders a GFM table in a list item inside a blockquote")
    void rendersTableInListItemInBlockquote() {
        MarkdownView view = MarkdownView.builder()
            .source("> - Sizes:\n>\n>   | Size | Stock |\n>   | --- | --- |\n>   | S | 3 |")
            .build();
        Buffer buffer = renderInto(view, 30, 3);

        assertThat(row(buffer, 0)).isEqualTo("│ • Sizes:");
        assertThat(row(buffer, 1)).startsWith("│   Size").endsWith("Stock");
        assertThat(row(buffer, 2)).startsWith("│   S ").endsWith("3");
    }

    @Test
    @DisplayName("renders a fenced code block in a blockquote inside a list item")
    void rendersFencedCodeBlockInBlockquoteInListItem() {
        MarkdownView view = MarkdownView.builder()
            .source("- Output:\n\n  > ```\n  > ok\n  > ```\n- Done")
            .build();
        Buffer buffer = renderInto(view, 16, 5);

        BufferAssertions.assertThat(buffer).hasContent(
            "• Output:       ",
            "  │ ╭──────────╮",
            "  │ │ok        │",
            "  │ ╰──────────╯",
            "• Done          ");
    }

    @Test
    @DisplayName("renders a thematic break as a row of horizontal-rule glyphs")
    void rendersThematicBreak() {
        MarkdownView view = MarkdownView.builder().source("---").build();
        Buffer buffer = renderInto(view, 6, 1);

        for (int x = 0; x < 6; x++) {
            assertThat(buffer.get(x, 0).symbol()).isEqualTo("─");
        }
    }

    @Test
    @DisplayName("renders a fenced code block inside a rounded border with the info string as title")
    void rendersFencedCodeBlock() {
        MarkdownView view = MarkdownView.builder()
            .source("```java\nint x = 1;\n```")
            .build();
        Buffer buffer = renderInto(view, 20, 4);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("╭");
        assertThat(buffer.get(1, 0).symbol()).isEqualTo("j");
        assertThat(buffer.get(2, 0).symbol()).isEqualTo("a");
        assertThat(buffer.get(0, 2).symbol()).isEqualTo("╰");
        assertThat(buffer.get(1, 1).symbol()).isEqualTo("i");
    }

    @Test
    @DisplayName("renders a fenced code block inside a list item, indented under the item")
    void rendersFencedCodeBlockInListItem() {
        MarkdownView view = MarkdownView.builder()
            .source("1. It threw:\n   ```java\n   IllegalStateException\n   ```\n2. Then it was parked")
            .build();
        Buffer buffer = renderInto(view, 30, 6);

        assertThat(row(buffer, 0)).endsWith("It threw:");
        // the code block is drawn under the item text, at the item's indent
        int indent = row(buffer, 0).indexOf("It");
        assertThat(row(buffer, 1)).startsWith(" ".repeat(indent) + "╭java");
        assertThat(row(buffer, 2)).isEqualTo(" ".repeat(indent) + "│IllegalStateException" + " ".repeat(30 - indent - 23) + "│");
        assertThat(row(buffer, 3)).startsWith(" ".repeat(indent) + "╰─");
        assertThat(row(buffer, 3)).endsWith("╯");
        assertThat(row(buffer, 4)).contains("Then it was parked");
    }

    private static String row(Buffer buffer, int y) {
        StringBuilder sb = new StringBuilder();
        for (int x = 0; x < buffer.width(); x++) {
            sb.append(buffer.get(x, y).symbol());
        }
        return sb.toString().replaceAll("\\s+$", "");
    }

    @Test
    @DisplayName("renders an HTML block as dim escaped text")
    void rendersHtmlBlock() {
        MarkdownView view = MarkdownView.builder()
            .source("<div>hi</div>")
            .build();
        Buffer buffer = renderInto(view, 20, 1);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("<");
        assertThat(buffer.get(0, 0).style().addModifiers()).contains(Modifier.DIM);
    }

    @Test
    @DisplayName("renders a GFM table with header and rows")
    void rendersTable() {
        String md = "| Name | Age |\n| --- | --- |\n| Ada | 36 |\n| Bob | 47 |";
        MarkdownView view = MarkdownView.builder().source(md).build();
        Buffer buffer = renderInto(view, 20, 3);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("N");
        assertThat(buffer.get(0, 0).style().addModifiers()).contains(Modifier.BOLD);
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("A");
        assertThat(buffer.get(0, 2).symbol()).isEqualTo("B");
    }

    @Test
    @DisplayName("sizes table columns to their content instead of equal percentages (#457)")
    void sizesTableColumnsFromContent() {
        String md = "| Field | Value |\n|---|---|\n| Order ID | ORD-1003 |\n| Items | 1x TSHIRT, 1x CAP, 2x MUG |";
        MarkdownView view = MarkdownView.builder().source(md).build();
        Buffer buffer = renderInto(view, 80, 4);

        // The key column is as wide as "Order ID" (8), not half the width;
        // the value column starts right after it plus one space (x = 9).
        assertThat(row(buffer, 0)).startsWith("Field    Value");
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("O"); // "Order ID"
        assertThat(buffer.get(9, 1).symbol()).isEqualTo("O"); // "ORD-1003" at x=9, not x=40
        assertThat(buffer.get(9, 2).symbol()).isEqualTo("1"); // "1x TSHIRT..." at x=9
    }

    @Test
    @DisplayName("keeps a narrow column narrow when a table is width-constrained (#457)")
    void narrowColumnKeepsWidthWhenConstrained() {
        String md = "| ID | Description |\n|---|---|\n| 1 | A very long description that exceeds available space |";
        MarkdownView view = MarkdownView.builder().source(md).build();
        Buffer buffer = renderInto(view, 20, 2);

        // "ID" keeps width 2; "Description" starts at x = 3 (2 + 1 spacing)
        assertThat(buffer.get(0, 0).symbol()).isEqualTo("I");
        assertThat(buffer.get(3, 0).symbol()).isEqualTo("D");
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("1");
        assertThat(buffer.get(3, 1).symbol()).isEqualTo("A");
    }

    @Test
    @DisplayName("scrolls past the first chunk when scroll is set")
    void scrollsContent() {
        // Layout produces: heading(1) + rule(1) + spacer(1) + paragraph(1) = 4 rows
        // before "body line two". Skip those four to reveal the second paragraph.
        MarkdownView view = MarkdownView.builder()
            .source("# Title\n\nbody line one\n\nbody line two")
            .scroll(6)
            .build();
        Buffer buffer = renderInto(view, 20, 1);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("b");
        assertThat(buffer.get(10, 0).symbol()).isEqualTo("t");
    }

    @Test
    @DisplayName("renders an image as bracketed alt text plus URL")
    void rendersImage() {
        MarkdownView view = MarkdownView.builder()
            .source("![cat](https://x/y.png)")
            .build();
        Buffer buffer = renderInto(view, 40, 1);

        assertThat(buffer.get(0, 0).symbol()).isEqualTo("[");
        assertThat(buffer.get(1, 0).symbol()).isEqualTo("i");
    }

    @Test
    @DisplayName("partially renders a fenced code block when viewport is shorter than the block")
    void rendersPartialCodeBlock() {
        // 3-line code block = 5 rows total (top border + 3 lines + bottom border).
        // Give only 3 rows — Block renders: top border, 1 content line, bottom border.
        MarkdownView view = MarkdownView.builder()
            .source("```\nline1\nline2\nline3\n```")
            .build();
        Buffer buffer = renderInto(view, 20, 3);

        // Top border visible
        assertThat(buffer.get(0, 0).symbol()).isEqualTo("╭");
        // First code line visible
        assertThat(buffer.get(1, 1).symbol()).isEqualTo("l");
        assertThat(buffer.get(5, 1).symbol()).isEqualTo("1");
        // Bottom border (Block closes within available height)
        assertThat(buffer.get(0, 2).symbol()).isEqualTo("╰");
    }

    @Test
    @DisplayName("renders a code block preceded by text when only partial code block fits")
    void rendersPartialCodeBlockAfterText() {
        // Paragraph takes 1 row, spacer 1 row, code block needs 3 rows (border + 1 line + border).
        // Give 4 rows total — paragraph(1) + spacer(1) + partial code block(2 of 3).
        MarkdownView view = MarkdownView.builder()
            .source("hello\n\n```\ncode\n```")
            .build();
        Buffer buffer = renderInto(view, 20, 4);

        // First row: paragraph
        assertThat(buffer.get(0, 0).symbol()).isEqualTo("h");
        // Row 3 (index 2): top border of code block
        assertThat(buffer.get(0, 2).symbol()).isEqualTo("╭");
        // Row 4 (index 3): bottom border (only 2 rows for a 3-row code block)
        assertThat(buffer.get(0, 3).symbol()).isEqualTo("╰");
    }

    @Test
    @DisplayName("renders bottom of a code block when top is scrolled off-screen")
    void rendersCodeBlockScrolledFromTop() {
        // 1-line code block = 3 rows (top border + content + bottom border).
        // Viewport must be smaller than content so scrolling is possible.
        // Scroll by 1 so the top border is off-screen — should show content + bottom border.
        MarkdownView view = MarkdownView.builder()
            .source("```\ncode\n```")
            .scroll(1)
            .build();
        Buffer buffer = renderInto(view, 20, 2);

        // Row 0: code content (top border scrolled away)
        assertThat(buffer.get(1, 0).symbol()).isEqualTo("c");
        // Row 1: bottom border
        assertThat(buffer.get(0, 1).symbol()).isEqualTo("╰");
    }

    @Test
    @DisplayName("renders only bottom border when code block is mostly scrolled off")
    void rendersCodeBlockBottomBorderOnly() {
        // 1-line code block = 3 rows. Viewport must be smaller than content.
        // Scroll by 2 — only bottom border remains visible.
        MarkdownView view = MarkdownView.builder()
            .source("```\ncode\n```")
            .scroll(2)
            .build();
        Buffer buffer = renderInto(view, 20, 1);

        // Row 0: bottom border only
        assertThat(buffer.get(0, 0).symbol()).isEqualTo("╰");
    }

    @Test
    @DisplayName("computeHeight returns 0 for non-positive widths")
    void computeHeightZero() {
        MarkdownView view = MarkdownView.builder().source("# Title").build();
        assertThat(view.computeHeight(0)).isZero();
        assertThat(view.computeHeight(-5)).isZero();
    }

    @Test
    @DisplayName("computeHeight reports height that scales with wrap width")
    void computeHeightWraps() {
        // Long single paragraph; narrower widths require more rows.
        String prose = "alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu nu";
        MarkdownView view = MarkdownView.builder().source(prose).build();

        int wide = view.computeHeight(80);
        int narrow = view.computeHeight(20);

        assertThat(wide).isEqualTo(1);
        assertThat(narrow).isGreaterThan(wide);
    }

    @Test
    @DisplayName("computeHeight accounts for outer Block chrome")
    void computeHeightWithBlock() {
        MarkdownView plain = MarkdownView.builder().source("# Title").build();
        MarkdownView boxed = MarkdownView.builder()
            .source("# Title")
            .block(Block.bordered())
            .build();

        // ALL borders add 2 rows of vertical chrome.
        assertThat(boxed.computeHeight(20)).isEqualTo(plain.computeHeight(20) + 2);
    }

    @Test
    @DisplayName("survives streaming a partial document one character at a time")
    void survivesStreaming() {
        String full = "# Hello\n\nthis is **bold** and `code` and a [link](https://example.com).";
        for (int len = 1; len <= full.length(); len++) {
            MarkdownView view = MarkdownView.builder().source(full.substring(0, len)).build();
            renderInto(view, 30, 6);
        }
    }

    @Test
    @DisplayName("scroll clamp prevents scrolling past content bottom")
    void scrollClampPreventsBlankScreen() {
        // 5 content rows: "line one" / blank / "line two" / blank / "line three"
        // Viewport height 3 → clamp = max(0, 5-3) = 2 → shows rows 2-4
        String source = "line one\n\nline two\n\nline three";

        MarkdownView scrolled = MarkdownView.builder()
            .source(source)
            .scroll(Integer.MAX_VALUE)
            .build();
        Buffer scrolledBuf = renderInto(scrolled, 30, 3);

        // Row 0: "line two", Row 1: blank, Row 2: "line three"
        BufferAssertions.assertThat(scrolledBuf)
            .hasSymbolAt(0, 0, "l")
            .hasSymbolAt(5, 0, "t")
            .hasSymbolAt(7, 0, "o")
            .hasSymbolAt(0, 2, "l")
            .hasSymbolAt(5, 2, "t")
            .hasSymbolAt(9, 2, "e");
    }

    @Test
    @DisplayName("scroll clamp with content shorter than viewport stays at top")
    void scrollClampContentShorterThanViewport() {
        // 1 content row, 5-row viewport → clamp = max(0, 1-5) = 0
        MarkdownView scrolled = MarkdownView.builder()
            .source("hello")
            .scroll(Integer.MAX_VALUE)
            .build();
        Buffer buf = renderInto(scrolled, 30, 5);

        BufferAssertions.assertThat(buf)
            .hasSymbolAt(0, 0, "h")
            .hasSymbolAt(4, 0, "o");
    }

    @Test
    @DisplayName("computeHeight supports deriving max scroll, with and without block chrome")
    void computeHeightDerivesMaxScroll() {
        // 5 content rows: "line one" / blank / "line two" / blank / "line three"
        String source = "line one\n\nline two\n\nline three";
        MarkdownView plain = MarkdownView.builder().source(source).build();
        MarkdownView bordered = MarkdownView.builder().source(source).block(Block.bordered()).build();

        // maxScroll = computeHeight(width) - viewportHeight (chrome cancels out)
        assertThat(Math.max(0, plain.computeHeight(30) - 3)).isEqualTo(2);
        assertThat(Math.max(0, plain.computeHeight(30) - 5)).isEqualTo(0);
        // 5 content rows + 2 border rows = 7 total; viewport 5 -> content area 3 -> max 2
        assertThat(Math.max(0, bordered.computeHeight(30) - 5)).isEqualTo(2);
        assertThat(Math.max(0, bordered.computeHeight(30) - 7)).isEqualTo(0);
    }

    @Test
    @DisplayName("scroll clamp with content exactly fitting viewport stays at top")
    void scrollClampContentExactlyFitsViewport() {
        // 5 content rows, 5-row viewport → clamp = max(0, 5-5) = 0
        String source = "line one\n\nline two\n\nline three";

        MarkdownView scrolled = MarkdownView.builder()
            .source(source)
            .scroll(Integer.MAX_VALUE)
            .build();
        Buffer buf = renderInto(scrolled, 30, 5);

        // All content visible from the top
        BufferAssertions.assertThat(buf)
            .hasSymbolAt(0, 0, "l")
            .hasSymbolAt(5, 0, "o")
            .hasSymbolAt(0, 2, "l")
            .hasSymbolAt(5, 2, "t")
            .hasSymbolAt(0, 4, "l")
            .hasSymbolAt(5, 4, "t");
    }

    @Test
    @DisplayName("Lines of a deeply nested list in a narrow view stay inside the block border")
    void narrowNestedListStaysInsideBorder() {
        String source = "- a\n  - b\n    - c\n      - d";
        MarkdownView view = MarkdownView.builder().source(source).block(Block.bordered()).build();
        Buffer buffer = Buffer.empty(new Rect(0, 0, 8, 7));

        view.render(buffer.area(), buffer);

        for (int y = 1; y < 6; y++) {
            assertThat(buffer.get(7, y).symbol()).as("right border on row " + y).isEqualTo("│");
        }
    }

    @Test
    @DisplayName("compact() suppresses blank lines between paragraphs")
    void compactModeSuppressesParagraphSpacing() {
        String source = "first paragraph\n\nsecond paragraph";

        MarkdownView standardView = MarkdownView.builder().source(source).build();
        Buffer standardBuffer = renderInto(standardView, 30, 3);
        assertThat(standardView.isCompact()).isFalse();
        assertThat(standardView.paragraphSpacing()).isEqualTo(1);
        // Row 0: first paragraph, Row 1: empty line, Row 2: second paragraph
        assertThat(standardBuffer.get(0, 0).symbol()).isEqualTo("f");
        assertThat(standardBuffer.get(0, 1).symbol()).isEqualTo(" ");
        assertThat(standardBuffer.get(0, 2).symbol()).isEqualTo("s");

        MarkdownView compactView = MarkdownView.builder().source(source).compact().build();
        Buffer compactBuffer = renderInto(compactView, 30, 3);
        assertThat(compactView.isCompact()).isTrue();
        assertThat(compactView.paragraphSpacing()).isEqualTo(0);
        // Row 0: first paragraph, Row 1: second paragraph (no blank line)
        assertThat(compactBuffer.get(0, 0).symbol()).isEqualTo("f");
        assertThat(compactBuffer.get(0, 1).symbol()).isEqualTo("s");
    }

    @Test
    @DisplayName("paragraphSpacing(int) configures blank line count between paragraphs")
    void paragraphSpacingConfiguresBlankLines() {
        String source = "p1\n\np2";

        MarkdownView view = MarkdownView.builder().source(source).paragraphSpacing(2).build();
        Buffer buffer = renderInto(view, 20, 5);
        assertThat(view.paragraphSpacing()).isEqualTo(2);
        assertThat(view.isCompact()).isFalse();

        // Row 0: p1, Row 1: space, Row 2: space, Row 3: p2
        assertThat(buffer.get(0, 0).symbol()).isEqualTo("p");
        assertThat(buffer.get(0, 1).symbol()).isEqualTo(" ");
        assertThat(buffer.get(0, 2).symbol()).isEqualTo(" ");
        assertThat(buffer.get(0, 3).symbol()).isEqualTo("p");
    }

    @Test
    @DisplayName("paragraphSpacing rejects negative value")
    void paragraphSpacingRejectsNegative() {
        assertThatThrownBy(() -> MarkdownView.builder().paragraphSpacing(-1))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("computeHeight reflects compact mode")
    void compactModeAffectsComputeHeight() {
        String source = "# Title\n\nfirst paragraph\n\nsecond paragraph";
        MarkdownView standard = MarkdownView.builder().source(source).build();
        MarkdownView compact = MarkdownView.builder().source(source).compact().build();

        // Standard: title(1) + rule(1) + spacer(1) + p1(1) + spacer(1) + p2(1) = 6
        assertThat(standard.computeHeight(80)).isEqualTo(6);
        // Compact: title(1) + rule(1) + p1(1) + p2(1) = 4
        assertThat(compact.computeHeight(80)).isEqualTo(4);
    }

    @Test
    @DisplayName("compact() suppresses blank lines between paragraphs inside blockquotes")
    void compactModeInBlockquote() {
        String source = "> quote 1\n>\n> quote 2";

        MarkdownView standard = MarkdownView.builder().source(source).build();
        Buffer standardBuf = renderInto(standard, 30, 3);
        // Row 1 is a quote spacer line ("│ ")
        assertThat(standardBuf.get(0, 1).symbol()).isEqualTo("│");
        assertThat(standardBuf.get(2, 1).symbol()).isEqualTo(" ");

        MarkdownView compact = MarkdownView.builder().source(source).compact().build();
        Buffer compactBuf = renderInto(compact, 30, 3);
        // Row 0: quote 1, Row 1: quote 2 directly
        assertThat(compactBuf.get(0, 0).symbol()).isEqualTo("│");
        assertThat(compactBuf.get(2, 0).symbol()).isEqualTo("q");
        assertThat(compactBuf.get(0, 1).symbol()).isEqualTo("│");
        assertThat(compactBuf.get(2, 1).symbol()).isEqualTo("q");
    }
}
