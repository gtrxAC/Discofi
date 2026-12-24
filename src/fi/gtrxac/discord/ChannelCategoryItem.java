package fi.gtrxac.discord;

import fi.gtrxac.bluewap.ui.*;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

public class ChannelCategoryItem extends Item {
    private String text;
    private RichTextItem richText;

    private static int padding;

    public ChannelCategoryItem(String text) {
        super(false);
        this.text = text;
    }

    public void draw(Graphics g, ListScreen screen, int width, boolean highlighted) {
        g.setColor(Theme.channelCategoryBackground);
        g.fillRect(0, -screen.itemPadding, width, height + screen.itemPadding*2);

        g.setColor(Theme.channelCategoryText);
        richText.draw(g, highlighted, padding, padding);
    }

    public void recalc(int width) {
        padding = Fonts.height/7;
        richText = new MessageParser(text, Fonts.bold, false, true).parse();
        richText.recalcSingleLine(width - padding*2);
        height = richText.height + padding*2;
    }
}