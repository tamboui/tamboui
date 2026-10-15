/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.toolkit.elements;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.tamboui.css.Styleable;
import dev.tamboui.css.cascade.CssStyleResolver;
import dev.tamboui.layout.Constraint;
import dev.tamboui.layout.Direction;
import dev.tamboui.layout.Flex;
import dev.tamboui.layout.Layout;
import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.terminal.Frame;
import dev.tamboui.text.Line;
import dev.tamboui.text.Span;
import dev.tamboui.toolkit.element.ContainerElement;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.toolkit.element.Size;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.toolkit.event.KeyEventHandler;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.Clear;
import dev.tamboui.widgets.block.Block;
import dev.tamboui.widgets.block.BorderType;
import dev.tamboui.widgets.block.Borders;
import dev.tamboui.widgets.block.Title;

/**
 * A dialog element that auto-centers in its parent area.
 * <p>
 * DialogElement simplifies creating modal dialogs by automatically:
 * <ul>
 *   <li>Centering the dialog in the parent area</li>
 *   <li>Clearing the background before rendering</li>
 *   <li>Calculating dimensions from content (or using fixed dimensions)</li>
 * </ul>
 * <p>
 * Layout properties for dialog content can be set via CSS or programmatically:
 * <ul>
 *   <li>{@code direction} - Layout direction: "horizontal"/"row" or "vertical"/"column"</li>
 *   <li>{@code flex} - Flex positioning mode: "start", "center", "end", "space-between", "space-around", "space-evenly"</li>
 *   <li>{@code spacing} - Gap between children in cells</li>
 * </ul>
 * <p>
 * Programmatic values override CSS values when both are set.
 *
 * <h2>Key Event Handling</h2>
 * <p>
 * DialogElement is modal and consumes all keyboard events so they do not leak
 * to elements behind the dialog. Keys are dispatched in the following order:
 * <ol>
 *   <li><b>Children first:</b> Dispatched to child elements with {@code focused=true},
 *       allowing interactive components like {@code textInput()} to handle typing, cursor, and edit keys.</li>
 *   <li><b>Content-key hook:</b> If no child handles the key, the handler registered via
 *       {@link #onKey(KeyEventHandler)} is called. This allows dialog owners to handle
 *       scrolling, paging, or custom navigation keys without having to subclass child elements.</li>
 *   <li><b>Escape:</b> Triggers {@link #onCancel(Runnable)} if configured.</li>
 *   <li><b>Enter:</b> Triggers {@link #onConfirm(Runnable)} if configured.</li>
 *   <li><b>Modal consume-all:</b> Any remaining unhandled keys are consumed (returning {@code EventResult.HANDLED}).</li>
 * </ol>
 *
 * <pre>{@code
 * dialog("Confirm Delete",
 *     text("Delete 3 files?"),
 *     text("[y] Yes  [n] No").dim()
 * ).rounded().borderColor(Color.YELLOW)
 * }</pre>
 */
public final class DialogElement extends ContainerElement<DialogElement> {

    private String title;
    private BorderType borderType = BorderType.PLAIN;
    private Color borderColor;
    private Integer fixedWidth;
    private Integer fixedHeight;
    private int minWidth = 20;
    private int padding = 2;
    private Direction direction;
    private Flex flex;
    private Integer spacing;
    private Runnable onConfirm;
    private Runnable onCancel;
    private KeyEventHandler onKey;

    /**
     * Creates a new dialog element with default settings.
     */
    public DialogElement() {
    }

    /**
     * Creates a new dialog element with the given title and children.
     *
     * @param title the dialog title
     * @param children the child elements to display in the dialog
     */
    public DialogElement(String title, Element... children) {
        this.title = title;
        this.children.addAll(Arrays.asList(children));
    }

    /**
     * Creates a new dialog element with the given children.
     *
     * @param children the child elements to display in the dialog
     */
    public DialogElement(Element... children) {
        this.children.addAll(Arrays.asList(children));
    }

    /**
     * Sets the dialog title.
     *
     * @param title the dialog title
     * @return this element
     */
    public DialogElement title(String title) {
        this.title = title;
        return this;
    }

    /**
     * Sets the border type to rounded.
     *
     * @return this element
     */
    public DialogElement rounded() {
        this.borderType = BorderType.ROUNDED;
        return this;
    }

    /**
     * Sets the border type to double.
     *
     * @return this element
     */
    public DialogElement doubleBorder() {
        this.borderType = BorderType.DOUBLE;
        return this;
    }

    /**
     * Sets the border type.
     *
     * @param type the border type
     * @return this element
     */
    public DialogElement borderType(BorderType type) {
        this.borderType = type;
        return this;
    }

    /**
     * Sets the border color.
     *
     * @param color the border color
     * @return this element
     */
    public DialogElement borderColor(Color color) {
        this.borderColor = color;
        return this;
    }

    /**
     * Sets a fixed width for the dialog.
     *
     * @param width the fixed width in cells
     * @return this element
     */
    public DialogElement width(int width) {
        this.fixedWidth = width;
        return this;
    }

    /**
     * Sets a fixed height for the dialog.
     *
     * @param height the fixed height in cells
     * @return this element
     */
    public DialogElement length(int height) {
        this.fixedHeight = height;
        return this;
    }

    /**
     * Sets the minimum width for the dialog.
     *
     * @param minWidth the minimum width in cells
     * @return this element
     */
    public DialogElement minWidth(int minWidth) {
        this.minWidth = minWidth;
        return this;
    }

    /**
     * Sets the padding around content for width calculation.
     *
     * @param padding the padding in cells
     * @return this element
     */
    public DialogElement padding(int padding) {
        this.padding = padding;
        return this;
    }

    /**
     * Sets the layout direction for children.
     * <p>
     * Can also be set via CSS {@code direction} property.
     *
     * @param direction the layout direction
     * @return this dialog for chaining
     */
    public DialogElement direction(Direction direction) {
        this.direction = direction;
        return this;
    }

    /**
     * Sets the layout direction to horizontal.
     *
     * @return this dialog for chaining
     */
    public DialogElement horizontal() {
        this.direction = Direction.HORIZONTAL;
        return this;
    }

    /**
     * Sets the layout direction to vertical.
     *
     * @return this dialog for chaining
     */
    public DialogElement vertical() {
        this.direction = Direction.VERTICAL;
        return this;
    }

    /**
     * Sets the flex layout mode for positioning children.
     * <p>
     * Can also be set via CSS {@code flex} property.
     *
     * @param flex the flex mode
     * @return this dialog for chaining
     */
    public DialogElement flex(Flex flex) {
        this.flex = flex;
        return this;
    }

    /**
     * Sets the spacing (gap) between children.
     * <p>
     * Can also be set via CSS {@code spacing} property.
     *
     * @param spacing the spacing in cells
     * @return this dialog for chaining
     */
    public DialogElement spacing(int spacing) {
        this.spacing = spacing;
        return this;
    }

    /**
     * Sets the callback to run when the dialog is confirmed (Enter key).
     *
     * @param callback the callback to run on confirmation
     * @return this element
     */
    public DialogElement onConfirm(Runnable callback) {
        this.onConfirm = callback;
        return this;
    }

    /**
     * Sets the callback to run when the dialog is cancelled (Escape key).
     *
     * @param callback the callback to run on cancellation
     * @return this element
     */
    public DialogElement onCancel(Runnable callback) {
        this.onCancel = callback;
        return this;
    }

    /**
     * Sets a custom key event handler for this dialog.
     * <p>
     * The handler is invoked for keys not handled by the dialog's children,
     * before the dialog's own Escape (cancel) and Enter (confirm) actions and
     * the modal consume-all fallback. This is ideal for handling scrolling,
     * paging, or custom navigation keys without having to subclass child elements.
     *
     * @param handler the key event handler
     * @return this element for chaining
     */
    public DialogElement onKey(KeyEventHandler handler) {
        this.onKey = handler;
        this.keyHandler = handler;
        return this;
    }

    @Override
    public DialogElement onKeyEvent(KeyEventHandler handler) {
        return onKey(handler);
    }

    @Override
    public KeyEventHandler keyEventHandler() {
        return onKey != null ? onKey : keyHandler;
    }

    /**
     * Handles key events for the dialog.
     * <p>
     * Routes events to children first with {@code focused=true} so interactive content
     * (such as text inputs) can handle keys even when the router offered them to the dialog
     * as unfocused. If no child handles the key, the {@link #onKey} handler is invoked.
     * Then handles Escape for cancel and Enter for confirm.
     * Being modal, the dialog consumes all key events.
     */
    @Override
    public EventResult handleKeyEvent(KeyEvent event, boolean focused) {
        // Route to children first as focused (a modal dialog owns keys while shown)
        for (Element child : children) {
            if (child.handleKeyEvent(event, true) == EventResult.HANDLED) {
                return EventResult.HANDLED;
            }
        }

        // Content-key hook (e.g. for scrolling, paging, or custom navigation)
        if (onKey != null) {
            EventResult keyResult = onKey.handle(event);
            if (keyResult != null && keyResult.isHandled()) {
                return keyResult;
            }
        }

        // Handle Escape to cancel. isCancel()/isConfirm() both ignore release events, so a
        // key does not fire onCancel/onConfirm twice under FULL.
        if (event.isCancel()) {
            if (onCancel != null) {
                onCancel.run();
            }
            return EventResult.HANDLED;
        }

        // Handle Enter to confirm
        if (event.isConfirm()) {
            if (onConfirm != null) {
                onConfirm.run();
            }
            return EventResult.HANDLED;
        }

        return EventResult.HANDLED; // Modal: consume all events
    }

    @Override
    public Constraint constraint() {
        // Dialog fills parent area (it centers itself within)
        return Constraint.fill();
    }

    @Override
    public Size preferredSize(int availableWidth, int availableHeight, RenderContext context) {
        // Calculate width
        int width;
        if (fixedWidth != null) {
            width = fixedWidth;
        } else {
            // Calculate based on children, title, and minimum
            int childrenWidth = 0;
            if (!children.isEmpty()) {
                Direction effectiveDirection = this.direction != null ? this.direction : Direction.VERTICAL;

                if (effectiveDirection == Direction.HORIZONTAL) {
                    // Horizontal: sum widths of all children
                    for (Element child : children) {
                        childrenWidth += child.preferredSize(availableWidth, availableHeight, context).widthOr(0);
                    }

                    // Add spacing between children (n-1 spacings)
                    int effectiveSpacing = this.spacing != null ? this.spacing : 0;
                    if (children.size() > 1) {
                        childrenWidth += effectiveSpacing * (children.size() - 1);
                    }
                } else {
                    // Vertical: max width of all children
                    for (Element child : children) {
                        childrenWidth = Math.max(childrenWidth, child.preferredSize(availableWidth, availableHeight, context).widthOr(0));
                    }
                }
            }

            // Calculate title width (same logic as calculateWidth private method)
            int titleWidth = title != null ? title.length() : 0;
            int contentWidth = Math.max(Math.max(minWidth, titleWidth), childrenWidth);

            // Add padding (left and right) and borders (2)
            width = contentWidth + padding * 2 + 2;
        }

        // Calculate height
        int height = calculateHeight();

        return Size.of(width, height);
    }

    @Override
    public Map<String, String> styleAttributes() {
        Map<String, String> attrs = new LinkedHashMap<>(super.styleAttributes());
        if (title != null) {
            attrs.put("title", title);
        }
        return Collections.unmodifiableMap(attrs);
    }

    @Override
    protected void renderContent(Frame frame, Rect area, RenderContext context) {
        if (area.isEmpty()) {
            return;
        }

        // Calculate dialog dimensions
        int dialogWidth = calculateWidth(area);
        int dialogHeight = calculateHeight();

        // Ensure dialog fits in available area
        dialogWidth = Math.min(dialogWidth, area.width());
        dialogHeight = Math.min(dialogHeight, area.height());

        // Center the dialog
        int x = (area.width() - dialogWidth) / 2;
        int y = (area.height() - dialogHeight) / 2;
        Rect dialogArea = new Rect(area.x() + x, area.y() + y, dialogWidth, dialogHeight);

        // Clear the dialog area first
        frame.renderWidget(Clear.INSTANCE, dialogArea);

        // Build the block
        Block.Builder blockBuilder = Block.builder()
            .borders(Borders.ALL)
            .borderType(borderType)
            .style(context.currentStyle())
            .styleResolver(styleResolver(context));

        if (borderColor != null) {
            blockBuilder.borderColor(borderColor);
        }

        if (title != null) {
            blockBuilder.title(Title.from(Line.from(Span.raw(title))));
        }

        Block block = blockBuilder.build();

        // Render the block
        frame.renderWidget(block, dialogArea);

        // Get inner area for children
        Rect innerArea = block.inner(dialogArea);
        if (innerArea.isEmpty() || children.isEmpty()) {
            return;
        }

        // Get CSS resolver for property resolution
        CssStyleResolver cssResolver = context.resolveStyle(this).orElse(null);

        // Resolve direction: programmatic > CSS > VERTICAL
        Direction effectiveDirection = this.direction;
        if (effectiveDirection == null && cssResolver != null) {
            effectiveDirection = cssResolver.direction().orElse(Direction.VERTICAL);
        } else if (effectiveDirection == null) {
            effectiveDirection = Direction.VERTICAL;
        }

        // Resolve flex: programmatic > CSS > START
        Flex effectiveFlex = this.flex;
        if (effectiveFlex == null && cssResolver != null) {
            effectiveFlex = cssResolver.flex().orElse(Flex.START);
        } else if (effectiveFlex == null) {
            effectiveFlex = Flex.START;
        }

        // Resolve spacing: programmatic > CSS > 0
        int effectiveSpacing = this.spacing != null ? this.spacing : 0;
        if (this.spacing == null && cssResolver != null) {
            effectiveSpacing = cssResolver.spacing().orElse(0);
        }

        // Layout children using resolved direction, flex, and spacing
        List<Constraint> constraints = new ArrayList<>();
        boolean isHorizontal = effectiveDirection == Direction.HORIZONTAL;
        for (Element child : children) {
            Constraint c = child.constraint();
            // Check CSS constraint if programmatic is null (width for horizontal, height for vertical)
            if (c == null && child instanceof Styleable) {
                CssStyleResolver childCss = context.resolveStyle((Styleable) child).orElse(null);
                if (childCss != null) {
                    c = isHorizontal
                            ? childCss.widthConstraint().orElse(null)
                            : childCss.heightConstraint().orElse(null);
                }
            }
            if (c == null) {
                // Use child's preferred size when no constraint is specified
                Size childSize = child.preferredSize(-1, -1, context);
                int preferredSizeValue = isHorizontal ? childSize.widthOr(1) : childSize.heightOr(1);
                c = Constraint.length(Math.max(1, preferredSizeValue));
            }
            constraints.add(c);
        }

        Layout layout = effectiveDirection == Direction.HORIZONTAL
            ? Layout.horizontal()
            : Layout.vertical();

        layout = layout.constraints(constraints.toArray(new Constraint[0]))
            .flex(effectiveFlex);

        if (effectiveSpacing > 0) {
            layout = layout.spacing(effectiveSpacing);
        }

        List<Rect> areas = layout.split(innerArea);

        // Render children
        for (int i = 0; i < children.size() && i < areas.size(); i++) {
            context.renderChild(children.get(i), frame, areas.get(i));
        }
    }

    private int calculateWidth(Rect area) {
        if (fixedWidth != null) {
            return fixedWidth;
        }

        // Calculate based on title and minimum
        int titleWidth = title != null ? title.length() + 4 : 0;
        return Math.max(minWidth, titleWidth) + padding * 2;
    }

    private int calculateHeight() {
        if (fixedHeight != null) {
            return fixedHeight;
        }

        // Calculate based on children's preferred heights
        int childrenHeight = 0;
        if (!children.isEmpty()) {
            Direction effectiveDirection = this.direction != null ? this.direction : Direction.VERTICAL;

            if (effectiveDirection == Direction.HORIZONTAL) {
                // Horizontal: max height of all children
                for (Element child : children) {
                    childrenHeight = Math.max(childrenHeight, child.preferredSize(-1, -1, null).heightOr(1));
                }
            } else {
                // Vertical: sum heights of all children
                for (Element child : children) {
                    childrenHeight += child.preferredSize(-1, -1, null).heightOr(1);
                }

                // Add spacing between children (n-1 spacings)
                int effectiveSpacing = this.spacing != null ? this.spacing : 0;
                if (children.size() > 1) {
                    childrenHeight += effectiveSpacing * (children.size() - 1);
                }
            }
        }

        // 2 for borders + children height
        return 2 + childrenHeight;
    }
}
