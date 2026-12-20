package fi.gtrxac.bluewap.ui;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;
import fi.gtrxac.bluewap.*;

/**
 * An item that lays out and renders RichTextParts (similar to HTML spans) which
 * can each have different font styles or even entirely custom rendering code,
 * e.g. inline images.
 * 
 * Add parts manually using addStringPart() (calculates word wrap) or addPart()
 * (for non-string parts).
 * 
 * This class does not handle HTML/Markdown/etc. parsing.
 * 
 * Individual parts are not currently selectable by the user.
 */
public class RichTextItem extends Item {
    private Vector parts;
    private RichTextPart[] calculatedParts;
    private int align;

    public RichTextItem() {
        this(Graphics.TOP | Graphics.LEFT);
    }

    public RichTextItem(int align) {
        super(false);
        this.parts = new Vector();
        this.align = align;
    }

    public void draw(Graphics g, ListScreen screen, int width, boolean highlighted) {
        g.setColor(Colors.stringItemText);
        draw(g, highlighted);
    }

    /**
     * Draw this item at a (x, y) offset relative to the item's top left corner.
     * 
     * This is usually what you want to use when drawing a RichTextItem embedded
     * inside another item.
     */
    public void draw(Graphics g, boolean highlighted, int x, int y) {
        g.translate(x, y);
        draw(g, highlighted);
        g.translate(-x, -y);
    }

    /**
     * Draw this item at the item's top left corner.
     */
    public void draw(Graphics g, boolean highlighted) {
        for (int i = 0; i < calculatedParts.length; i++) {
            if (calculatedParts[i].needsRecalc) {
                needRecalc();
            }
            else {
                calculatedParts[i].draw(g, highlighted);

                // debug - draw part borders:

                // int lastColor = g.getColor();
                // g.setColor(0xFF0000);
                // g.drawRect(calculatedParts[i].x, calculatedParts[i].y, calculatedParts[i].width, calculatedParts[i].height);
                // g.setColor(lastColor);
            }
        }
    }

    /**
     * Recalculate the layout for this item to be drawn as a multi-line item.
     */
    public void recalc(int width) {
        calculatedParts = null;
        Vector calculatedPartsVec = new Vector();

        int x = 0;
        int y = 0;
        int currLineHeight = 0;
        int currLineFirstIndex = 0;

        for (int i = 0; i < parts.size(); i++) {
            RichTextPart part = (RichTextPart) parts.elementAt(i);

            // 1. part is too wide to fit the screen -> split it into lines, add them, done
            if (part.width > width) {
                y += currLineHeight;

                RichTextPart[] brokenParts = part.breakToWidth(width);

                if (brokenParts.length > 0) {
                    for (int j = 0; j < brokenParts.length; j++) {
                        brokenParts[j].x = 0;
                        brokenParts[j].y = y;

                        if (j < brokenParts.length - 1) {
                            // not last part -> this line will only contain this part, so go to next line
                            y += brokenParts[j].height;
                        }
                        calculatedPartsVec.addElement(brokenParts[j]);
                    }

                    // further items will be placed to the right of the last broken part
                    RichTextPart lastPart = brokenParts[brokenParts.length - 1];
                    x = lastPart.width;
                    currLineHeight = lastPart.height;
                }

                currLineFirstIndex = calculatedPartsVec.size();
                continue;
            }

            int availableWidth = width - x;

            // 2. part is too wide for the available width -> calculate alignment for this line, and add a new line
            if (part.width > availableWidth) {
                x = 0;
                y += currLineHeight;
                currLineHeight = 0;
                currLineFirstIndex = calculatedPartsVec.size();

                // whitespace can be skipped at the start of a line
                if (part.isWhitespace()) continue;
            }

            // 3. place this part at the end of the current line
            part.x = x;
            part.y = y;
            calculatedPartsVec.addElement(part);
            currLineHeight = Math.max(currLineHeight, part.height);
            x += part.width;
        }

        recalcPostprocess(width, calculatedPartsVec);

        // height of the item is the height of all accumulated lines
        height = y + currLineHeight;
    }

    /**
     * Recalculate the layout for this item to be drawn as a single-line item.
     * Everything that surpasses the given width is not rendered.
     */
    public void recalcSingleLine(int width) {
        calculatedParts = null;
        Vector calculatedPartsVec = new Vector();

        int x = 0;
        int currLineHeight = 0;

        for (int i = 0; i < parts.size(); i++) {
            RichTextPart part = (RichTextPart) parts.elementAt(i);

            int availableWidth = width - x;
            boolean lastPart = false;

            // part is too wide for the available width -> truncate it
            if (part.width > availableWidth) {
                RichTextPart[] parts = part.breakToWidth(availableWidth);
                if (parts.length == 0) break;

                part = parts[0];
                lastPart = true;
            }

            // place this part at the end of the current line
            part.x = x;
            part.y = 0;
            calculatedPartsVec.addElement(part);
            currLineHeight = Math.max(currLineHeight, part.height);

            if (lastPart) break;

            x += part.width;
        }

        recalcPostprocess(width, calculatedPartsVec);

        height = currLineHeight;
    }

    private void recalcPostprocess(int width, Vector calculatedPartsVec) {
        // merge parts
        for (int i = 0; i < calculatedPartsVec.size() - 1; ) {
            RichTextPart currPart = (RichTextPart) calculatedPartsVec.elementAt(i);
            RichTextPart nextPart = (RichTextPart) calculatedPartsVec.elementAt(i + 1);
            if (currPart.y != nextPart.y) {
                i++;
                continue;
            }

            RichTextPart merged = currPart.merge(nextPart);
            if (merged == null) {
                i++;
                continue;
            }

            merged.x = currPart.x;
            merged.y = currPart.y;
            calculatedPartsVec.setElementAt(merged, i);
            calculatedPartsVec.removeElementAt(i + 1);
        }

        // discard parts that are only whitespace
        for (int i = 0; i < calculatedPartsVec.size() - 1; ) {
            RichTextPart part = (RichTextPart) calculatedPartsVec.elementAt(i);

            if (part.isWhitespace()) {
                calculatedPartsVec.removeElementAt(i);
            }
            else {
                i++;
            }
        }

        calculatedParts = new RichTextPart[calculatedPartsVec.size()];
        calculatedPartsVec.copyInto(calculatedParts);
        calculatedPartsVec = null;

        // calculate alignment for each part (for center or right alignment)
        if ((align & Graphics.LEFT) == 0 && calculatedParts.length > 0) {
            int lineBegin = 0;
            int lineEnd = 1;

            while (lineBegin < calculatedParts.length) {
                RichTextPart lineFirst = calculatedParts[lineBegin];
                int currentY = lineFirst.y;

                // find where this line ends, and thus which parts (begin-end range) belong to the same line
                if (lineEnd < calculatedParts.length) {
                    if (calculatedParts[lineEnd].y == currentY) {
                        lineEnd++;
                        continue;
                    }
                }

                // calculate the line's X offset based on the alignment, then offset each part
                RichTextPart lineLast = calculatedParts[lineEnd - 1];
                int availableWidth = width - lineLast.x - lineLast.width;
                int offset = getAlignedX(align, availableWidth);

                for (int i = lineBegin; i < lineEnd; i++) {
                    calculatedParts[i].x += offset;
                }

                // next line
                lineBegin = lineEnd;
                lineEnd++;
            }
        }
    }

    /**
     * Add a part to this item. For string parts, addStringPart should be used
     * instead of addPart.
     */
    public void addPart(RichTextPart part) {
        parts.addElement(part);
        needRecalc();
    }

    /**
     * Add a string part to this item. As this method calculates word
     * boundaries, the text argument should be as long as possible, i.e. avoid
     * calling this method multiple times for consecutive string parts that have
     * the same formatting.
     */
    public void addStringPart(String text, Font font) {
        if (text == null || text.length() == 0) return;
        
        String remainingText = text;
        boolean prevCharWhitespace;
        boolean thisCharWhitespace = Util.charIsWhitespace(remainingText.charAt(0));
        int i = 1;

        while (i < remainingText.length()) {
            prevCharWhitespace = thisCharWhitespace;
            thisCharWhitespace = Util.charIsWhitespace(remainingText.charAt(i));

            if (prevCharWhitespace == thisCharWhitespace) {
                i++;
                continue;
            }

            String substr = remainingText.substring(0, i);
            RichTextStringPart newPart = new RichTextStringPart(substr, font);
            parts.addElement(newPart);
            remainingText = remainingText.substring(i);
            i = 1;
        }
        if (remainingText.length() > 0) {
            RichTextStringPart newPart = new RichTextStringPart(remainingText, font);
            parts.addElement(newPart);
        }
        needRecalc();
    }

    /**
     * Get the width of this item.
     * The item must be recalc'ed at least once to get the width.
     */
    public int getWidth() {
        if (calculatedParts == null) return 0;

        int result = 0;

        for (int i = 0; i < calculatedParts.length; i++) {
            int thisPartEnd = calculatedParts[i].x + calculatedParts[i].width;

            if (thisPartEnd > result) {
                result = thisPartEnd;
            }
        }
        return result;
    }

    public void printParts() {
        for (int i = 0; i < parts.size(); i++) {
            RichTextPart part = (RichTextPart) parts.elementAt(i);

            System.out.println(i + ": " + part.toString());
        }
    }
}