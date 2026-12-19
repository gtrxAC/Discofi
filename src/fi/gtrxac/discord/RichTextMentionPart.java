package fi.gtrxac.bluewap.ui;

import java.util.Vector;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;

public class RichTextMentionPart extends RichTextStringPart {
    public RichTextMentionPart(String text) {
        super(text, Fonts.plain);
    }

    public void draw(Graphics g, boolean highlighted) {
        int lastColor = g.getColor();

        g.setFont(getFont());
        g.setColor(0xFF0000);
        g.fillRect(x, y, width, height);
        g.setColor(0x000000);
        g.drawString(getText(), x, y, 0);

        g.setColor(lastColor);
    }

    public RichTextStringPart createCopy(String newText) {
        return new RichTextMentionPart(newText);
    }

    public RichTextPart merge(RichTextPart other) {
        return null;
    }
}