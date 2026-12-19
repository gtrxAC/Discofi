package fi.gtrxac.discord;

import javax.microedition.lcdui.Image;
import fi.gtrxac.discord.core.util.LRUCache;

/**
 * LRU cache for custom emoji images.
 * 
 * Unlike the IconCache, emojis are not saved to persistent storage.
 * Entries are keyed by the emoji ID and the requested size; size 0 is used
 * for the original 24px image fetched from Discord.
 */
public class EmojiCache extends LRUCache {
    private static final int CACHE_SIZE = 16;

    public EmojiCache() {
        super(CACHE_SIZE);
    }

    public Image get(String emojiID) {
        return get(emojiID, 0);
    }

    public Image get(String emojiID, int size) {
        return (Image) super.get(emojiID + ":" + size);
    }

    public void set(String emojiID, Image emoji) {
        set(emojiID, 0, emoji);
    }

    public void set(String emojiID, int size, Image emoji) {
        super.set(emojiID + ":" + size, emoji);
    }
}
