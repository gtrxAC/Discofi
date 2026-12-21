package fi.gtrxac.discord;

import java.util.*;
import java.io.*;
import fi.gtrxac.bluewap.*;
import fi.gtrxac.bluewap.ui.*;
import fi.gtrxac.discord.core.model.*;
import fi.gtrxac.discord.util.*;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;
import tube42.lib.imagelib.ImageUtils;

public class IconManager implements Runnable {
    public static final IconCache iconCache = new IconCache();
    public static final EmojiCache emojiCache = new EmojiCache();
    private static final ResizedIconCache resizedIconCache = new ResizedIconCache();

    private static final Vector iconRequests = new Vector();
    private static final Vector emojiRequests = new Vector();

    public static Image get(User user, int size, MessageItem callback) {
        // User doesn't have an icon -> always null
        if (user.iconHash == null) return null;

        // Icon of the exact size directly available -> return it
        Image resizedIcon = resizedIconCache.get(user.iconHash, size);
        if (resizedIcon != null) return resizedIcon;

        // Icon available in cache -> queue a resize for it
        Image icon = iconCache.get(user.iconHash);
        if (icon != null) {
            addRequest(user, size, callback);
            return null;
        }

        // Icon not available -> queue a fetch for it
        addRequest(user, 0, callback);

        return null;
    }

    public static Image getEmoji(String emojiID, int size, RichTextEmojiPart callback) {
        // Emoji of the exact size directly available -> return it
        Image resizedEmoji = emojiCache.get(emojiID, size);
        if (resizedEmoji != null) return resizedEmoji;

        // Emoji available in cache -> queue a resize for it
        Image emoji = emojiCache.get(emojiID);
        if (emoji != null) {
            addEmojiRequest(emojiID, size, callback);
            return null;
        }

        // Emoji not available -> queue a fetch for it
        addEmojiRequest(emojiID, 0, callback);

        return null;
    }

    public static void reset() {
        resizedIconCache.clear();
        emojiCache.clear();
    }

    private static void addRequest(User user, int size, MessageItem callback) {
        synchronized (iconRequests) {
            // Find if there is an existing matching request
            for (int i = 0; i < iconRequests.size(); i++) {
                IconRequest req = (IconRequest) iconRequests.elementAt(i);
                
                if (req.user.iconHash.equals(user.iconHash) && req.targetSize == size) {
                    // matching request -> join it if we haven't already
                    if (req.callbacks.indexOf(callback) == -1) {
                        req.callbacks.addElement(callback);
                    }
                    return;
                }
            }

            // no matching request -> make a new one
            IconRequest req = new IconRequest(user, size, callback);
            iconRequests.addElement(req);
        }
    }

    private static void addEmojiRequest(String emojiID, int size, RichTextEmojiPart callback) {
        synchronized (emojiRequests) {
            // Find if there is an existing matching request
            for (int i = 0; i < emojiRequests.size(); i++) {
                EmojiRequest req = (EmojiRequest) emojiRequests.elementAt(i);

                if (req.emojiID.equals(emojiID) && req.targetSize == size) {
                    // matching request -> join it if we haven't already
                    if (req.callbacks.indexOf(callback) == -1) {
                        req.callbacks.addElement(callback);
                    }
                    return;
                }
            }

            // no matching request -> make a new one
            EmojiRequest req = new EmojiRequest(emojiID, size, callback);
            emojiRequests.addElement(req);
        }
    }

    /**
     * Callback
     */
    public static void iconFetchRequestFulfilled(IconRequest req, Image icon) {
        iconCache.set(req.user.iconHash, icon);
        iconRequestFulfilled(req);
    }

    private static void iconRequestFulfilled(IconRequest req) {
        iconRequests.removeElement(req);
        req.runCallbacks();
    }

    /**
     * Callback
     */
    public static void emojiFetchRequestFulfilled(EmojiRequest req, Image emoji) {
        emojiCache.set(req.emojiID, emoji);
        emojiRequestFulfilled(req);
    }

    private static void emojiRequestFulfilled(EmojiRequest req) {
        emojiRequests.removeElement(req);
        req.runCallbacks();
    }

    private Image loadedEmojiSheet;
    private int loadedEmojiSheetNumber;
    private int workerSleepCounter;

    /**
     * Worker thread that handles icon requests.
     */
    public void run() {
        while (true) {
            try {
                IconRequest req = null;
                EmojiRequest emojiReq = null;

                // Get the next pending request (fetch request that hasnt been started, or any resize request)
                synchronized (iconRequests) {
                    for (int i = 0; i < iconRequests.size(); i++) {
                        IconRequest checkReq = (IconRequest) iconRequests.elementAt(i);

                        if (!checkReq.isStarted || checkReq.targetSize != 0) {
                            req = checkReq;
                            break;
                        }
                    }
                }

                if (req == null) {
                    synchronized (emojiRequests) {
                        for (int i = 0; i < emojiRequests.size(); i++) {
                            EmojiRequest checkReq = (EmojiRequest) emojiRequests.elementAt(i);

                            if (!checkReq.isStarted || checkReq.targetSize != 0) {
                                emojiReq = checkReq;
                                break;
                            }
                        }
                    }
                }

                // No pending request -> wait a bit and check again
                if (req == null && emojiReq == null) {
                    Util.sleep((workerSleepCounter < 3) ? 40 : 200);
                    workerSleepCounter++;
                    continue;
                }

                workerSleepCounter = 0;

                if (req != null) {
                    if (req.targetSize == 0) {
                        // Handle fetch request
                        req.isStarted = true;

                        HTTPThread h = new HTTPThread(HTTPThread.ACTION_FETCH_ICON);
                        h.iconRequest = req;
                        h.start();
                    }
                    else {
                        // Handle resize request
                        Image icon = iconCache.get(req.user.iconHash);

                        if (icon == null) {
                            // Source image was evicted from the cache -> fetch it again
                            req.isStarted = false;
                            req.targetSize = 0;
                            continue;
                        }

                        icon = ImageUtils.resize(icon, req.targetSize, req.targetSize, true, true);

                        if (!Settings.squareAvatars) {
                            boolean smooth = (App.disp.numAlphaLevels() > 2);
                            icon = CircleCutout.make(icon, smooth);
                        }

                        resizedIconCache.set(req.user.iconHash, req.targetSize, icon);
                        iconRequestFulfilled(req);
                    }
                }
                else {
                    if (emojiReq.targetSize == 0) {
                        // Handle fetch request
                        emojiReq.isStarted = true;

                        long emojiID = Long.parseLong(emojiReq.emojiID);

                        if (emojiID < EmojiCodepoints.list.length) {
                            // Default emoji (ID is index)
                            int sheetNumber = (int) emojiID/45;
                            int sheetOffset = (int) (emojiID%45)*16;

                            if (sheetNumber != loadedEmojiSheetNumber) {
                                loadedEmojiSheet = null;
                                loadedEmojiSheet = Image.createImage("/e" + sheetNumber + ".png");
                                loadedEmojiSheetNumber = sheetNumber;
                            }

                            Image emojiImage = Image.createImage(
                                loadedEmojiSheet, sheetOffset, 0, 16, 16, Sprite.TRANS_NONE);

                            emojiFetchRequestFulfilled(emojiReq, emojiImage);
                        }
                        else {
                            // custom emoji (ID is actual ID)
                            HTTPThread h = new HTTPThread(HTTPThread.ACTION_FETCH_EMOJI);
                            h.emojiRequest = emojiReq;
                            h.start();
                        }
                    }
                    else {
                        // Handle resize request
                        Image emoji = emojiCache.get(emojiReq.emojiID);
                        long id = Long.parseLong(emojiReq.emojiID);

                        if (emoji == null) {
                            // Source image was evicted from the cache -> fetch it again
                            emojiReq.isStarted = false;
                            emojiReq.targetSize = 0;
                            continue;
                        }

                        int srcWidth = emoji.getWidth();
                        int srcHeight = emoji.getHeight();
                        int size = emojiReq.targetSize;

                        if (id < EmojiCodepoints.list.length) {
                            // Default emoji: pixel art-optimized scaling. Default emojis are all
                            // square, so no aspect ratio handling here.
                            emoji = pixelArtScale(emoji, size);
                        }
                        else {
                            // Custom emoji: basic filtered scaling.
                            // Scale to fit within the target size while keeping aspect ratio.
                            int[] newSize = Util.resizeFit(srcWidth, srcHeight, size, size, true);
                            int newWidth = newSize[0];
                            int newHeight = newSize[1];

                            emoji = ImageUtils.resize(emoji, newWidth, newHeight, true, true);
                        }

                        emojiCache.set(emojiReq.emojiID, size, emoji);
                        emojiRequestFulfilled(emojiReq);
                    }
                }
            }
            catch (Exception e) {
                e.printStackTrace();
                Util.sleep(250);
            }
        }
    }

    /**
     * Pixel art-optimized upscale for the default emojis (16x16).
     * 
     * The image is returned unscaled or integer scaled if the resulting size is
     * close enough to the requested size, with a little bit of tolerance.
     * The emoji renderer will handle the size difference by aligning the image
     * as it's drawn.
     * 
     * Otherwise, to maintain a somewhat crisp look, the image is first scaled
     * to the nearest higher integer scale without filtering, then scaled back
     * down to the requested size with filtering.
     */
    private static Image pixelArtScale(Image source, int size) {
        if (pixelArtScaleIsCloseEnough(source, size)) return source;

        // Downscale -> just do directly
        if (source.getWidth() > size) {
            return ImageUtils.resize(source, size, size, true, true);
        }

        int floorIntScale = size/16*16;
        if (pixelArtScaleIsCloseEnough(floorIntScale, size)) {
            return ImageUtils.resize(source, floorIntScale, floorIntScale, false, false);
        }

        int ceilIntScale = (size + 15)/16*16;
        Image result = ImageUtils.resize(source, ceilIntScale, ceilIntScale, false, false);

        if (pixelArtScaleIsCloseEnough(result, size)) return result;

        return ImageUtils.resize(result, size, size, true, false);
    }

    private static boolean pixelArtScaleIsCloseEnough(Image image, int requestedSize) {
        return pixelArtScaleIsCloseEnough(image.getWidth(), requestedSize);
    }

    private static boolean pixelArtScaleIsCloseEnough(int currentSize, int requestedSize) {
        // at least 90% and at most 110% the requested size
        return currentSize <= requestedSize*11/10 &&
            currentSize >= requestedSize*9/10;
    }

    /**
     * Code required to start the worker thread.
     */
    private IconManager() {}

    static {
        new Thread(new IconManager()).start();
    }
}