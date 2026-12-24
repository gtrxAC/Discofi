package fi.gtrxac.bluewap.ui;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;

public class RichTextNewlinePart extends RichTextPart {
    public RichTextNewlinePart(Font font) {
        this(font.getHeight());
    }

    public RichTextNewlinePart(int height) {
        this.height = height;
    }

    public void draw(Graphics g, boolean highlighted) {}

    /**
     * Break this part into multiple parts that fit into the given screen width in pixels.
     */
    public RichTextPart[] breakToWidth(int width) {
        RichTextPart[] result = new RichTextPart[1];
        result[0] = truncateToWidth(width);
        return result;
    }

    /**
     * Create a truncated version of this part that fits into the given width in
     * pixels. This is used for single-line rich text.
     * 
     * Returns a new part without modifying the existing one.
     * Generally for text, the part should end with "..."
     * Returns null if the part cannot be truncated.
     */
    public RichTextPart truncateToWidth(int width) {
        return new RichTextNewlinePart(height);
    }

    /**
     * Determine if this part only consists of whitespace; if it's safe to discard at the beginning/end of lines.
     */
    public boolean isWhitespace() {
        // false, because we don't want multiple newlines to collapse into one.
        return false;
    }

    /**
     * Try to merge this part with another part (this part on the left and the other part on the right).
     * Returns a new part without modifying the existing ones.
     * The result should be functionally identical to the two separate parts.
     * Returns null if the parts cannot be merged.
     */
    public RichTextPart merge(RichTextPart other) {
        return null;
    }

    public void needRecalc() {
        needsRecalc = true;
        AppBase.repaint();
    }
}