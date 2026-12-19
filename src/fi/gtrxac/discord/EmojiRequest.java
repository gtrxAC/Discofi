package fi.gtrxac.discord;

import java.util.*;
import fi.gtrxac.bluewap.ui.*;

/**
 * Emoji request given to IconManager.
 * 
 * Used for both fetch requests and resize requests.
 * For fetch requests, target size is 0.
 */
public class EmojiRequest {
    public String emojiID;
    public int targetSize;
    public Vector callbacks;
    public boolean isStarted;

    public EmojiRequest(String emojiID, int targetSize, RichTextEmojiPart part) {
        this.emojiID = emojiID;
        this.targetSize = targetSize;
        this.callbacks = new Vector();
        this.callbacks.addElement(part);
    }

    public void runCallbacks() {
        for (int i = 0; i < callbacks.size(); i++) {
            RichTextEmojiPart part = (RichTextEmojiPart) callbacks.elementAt(i);
            part.emojiLoaded();
        }
    }
}
