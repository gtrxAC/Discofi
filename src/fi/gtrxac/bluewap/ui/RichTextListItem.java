package fi.gtrxac.bluewap.ui;

import fi.gtrxac.bluewap.*;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import tube42.lib.imagelib.ImageUtils;

/**
 * Item for selectable lists.
 * 
 * For the correct layout, a BlankItem(0) should be added
 * before every cluster of ListItems.
 */
public class RichTextListItem extends AbstractListItem {
    private RichTextItem richText;

    public RichTextListItem(RichTextItem richText) {
        super();
        this.richText = richText;
    }

    /**
     * 'object' can be any application-defined object that this ListItem refers to.
     * It is simply stored by this class for later retrieval e.g. when the item is selected.
     */
    public RichTextListItem(RichTextItem richText, Object object) {
        super(object);
        this.richText = richText;
    }

    public void drawContent(Graphics g, ListScreen screen, int width, boolean highlighted, int x, int y) {
        g.translate(x, y);
        richText.draw(g, screen, width, highlighted);
        g.translate(-x, -y);
    }

    public void recalcContent(int contentWidth) {
        richText.recalcSingleLine(contentWidth);
    }
}