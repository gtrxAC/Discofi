package fi.gtrxac.discord;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import fi.gtrxac.bluewap.ui.*;

public class RichTextEmojiPart extends RichTextPart {
    private String emojiID;

    public RichTextEmojiPart(String emojiID) {
        this.emojiID = emojiID;
        width = Fonts.height;
        height = Fonts.height;
    }

    public void draw(Graphics g, boolean highlighted) {
        Image emoji = IconManager.getEmoji(emojiID, Fonts.height, this);

        if (emoji != null) {
            int emojiWidth = emoji.getWidth();
            int emojiHeight = emoji.getHeight();

            // The emoji has already been scaled to fit within Fonts.height while
            // keeping its aspect ratio; center it in the space reserved for it.
            int drawX = x + (width - emojiWidth) / 2;
            int drawY = y + (height - emojiHeight) / 2;
            g.drawImage(emoji, drawX, drawY, Graphics.TOP | Graphics.LEFT);
        }
        else {
            // Placeholder while the emoji is loading
            int lastColor = g.getColor();
            int margin = width/10;
            int size = width - margin*2;

            g.setColor(Theme.avatarPlaceholder);
            g.fillArc(x + margin, y + margin, size, size, 0, 360);

            g.setColor(lastColor);
        }
    }

    // Callback from IconManager
    public void emojiLoaded() {
        App.repaint();
    }

    /**
     * Break this part into multiple parts that fit into the given screen width in pixels.
     */
    public RichTextPart[] breakToWidth(int width) {
        RichTextPart[] result = new RichTextPart[1];
        result[0] = this;
        return result;
    }

    public RichTextPart truncateToWidth(int width) {
        return null;
    }

    /**
     * Determine if this part only consists of whitespace; if it's safe to discard at the beginning/end of lines.
     */
    public boolean isWhitespace() {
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
}