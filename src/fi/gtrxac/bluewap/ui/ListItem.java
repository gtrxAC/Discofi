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
public class ListItem extends AbstractListItem {
    public String text;
    private String displayText;

    public ListItem(String text) {
        super();
        this.text = text;
    }

    /**
     * 'object' can be any application-defined object that this ListItem refers to.
     * It is simply stored by this class for later retrieval e.g. when the item is selected.
     */
    public ListItem(String text, Object object) {
        super(object);
        this.text = text;
    }

    public void drawContent(Graphics g, ListScreen screen, int width, boolean highlighted, int x, int y) {
        g.setFont(Fonts.plain);
        g.drawString(displayText, x, y, 0);
    }

    public void recalcContent(int contentWidth) {
        displayText = Util.stringToWidth(text, Fonts.plain, contentWidth);
    }
}