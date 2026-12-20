package fi.gtrxac.discord;

import fi.gtrxac.bluewap.ui.*;
import fi.gtrxac.bluewap.*;
import fi.gtrxac.discord.core.model.*;
import cc.nnproject.json.*;
import java.util.Hashtable;
import java.io.*;

public class MessageParser {
    private String inputContent;
    private Hashtable inputMentions;
    private RichTextItem outputRichText;

    private int readOffset;
    private StringBuffer waitingBuffer;

    private static final String[] emojiCodepoints;

    /**
     * Load the list of Unicode codepoints for the supported default emojis.
     */
    static {
		InputStream is = null;
        String[] codepoints = null;
        
        try {
            is = new Object().getClass().getResourceAsStream("/e.txt");

            byte[] codepointsBytes = Util.readBytes(is);
            String codepointsString = Util.bytesToString(codepointsBytes);
            codepoints = Util.split(codepointsString, ",");
        }
        catch (Exception e) {
            e.printStackTrace();
            codepoints = new String[0];
        }
        finally {
            try { is.close(); } catch (Exception e) {}
        }

        emojiCodepoints = codepoints;
    }

    public MessageParser(Message message) {
        inputContent = message.content;
        inputMentions = message.mentions;
        outputRichText = new RichTextItem();
        waitingBuffer = new StringBuffer();

        if (inputContent == null) {
            inputContent = "";
        }
    }

    public RichTextItem parse() {
        while (readOffset < inputContent.length()) {
            if (parseEmojiAndMoveCursor()) continue;
            
            char currentChar = inputContent.charAt(readOffset);

            if (currentChar == '<' && parseMentionAndMoveCursor()) {
                continue;
            }
            else {
                waitingBuffer.append(currentChar);
                readOffset++;
            }
        }

        flushWaitingBuffer();
        return outputRichText;
    }

    private void flushWaitingBuffer() {
        if (waitingBuffer.length() == 0) return;

        outputRichText.addStringPart(waitingBuffer.toString(), Fonts.plain);
        waitingBuffer.setLength(0);
    }

    private boolean addOutputPart(RichTextPart part) {
        flushWaitingBuffer();
        outputRichText.addPart(part);
        return true;
    }

    private boolean addMentionPart(String text) {
        return addOutputPart(new RichTextMentionPart(text));
    }

    /**
     * See if any of the supported default emojis are at the cursor.
     */
    private boolean parseEmojiAndMoveCursor() {
        // We are going in opposite order so that flags are detected as
        // themselves rather than the regional indicators that they consist of,
        // because the regional indicators come first in the emoji list.
        
        for (int i = emojiCodepoints.length - 1; i >= 0; i--) {
            if (inputContent.startsWith(emojiCodepoints[i], readOffset)) {
                waitingBuffer.append("[" + i + "]");

                readOffset += emojiCodepoints[i].length();
                return true;
            }
        }
        return false;
    }

    private boolean parseMentionAndMoveCursor() {
        if (parseMention()) {
            int tagEndIndex = inputContent.indexOf(">", readOffset);
            readOffset = tagEndIndex + 1;
            return true;
        }
        return false;
    }

    /**
     * Try to parse a mention tag for channels, users, etc. that is inside < >.
     * Return true on success.
     */
    private boolean parseMention() {
        int tagEndIndex = inputContent.indexOf(">", readOffset);
        if (tagEndIndex == -1) return false;

        // Everything that's inside the < >
        String tagContent = inputContent.substring(readOffset + 1, tagEndIndex);
        if (tagContent.length() == 0) return false;

        if (tagContent.charAt(0) == '@') {
            // User mention
            String userID = tagContent.substring(1);
            return parseUserMention(userID);
        }
        else if (tagContent.charAt(0) == '#') {
            String channelID = tagContent.substring(1);
            return parseChannelMention(channelID);
        }
        else if (tagContent.charAt(0) == ':') {
            // Basic emoji
            return parseEmojiMention(tagContent.substring(1));
        }
        else if (tagContent.charAt(0) == 'a' && tagContent.length() > 1 && tagContent.charAt(1) == ':') {
            // Animated emoji
            return parseEmojiMention(tagContent.substring(2));
        }

        return false;
    }

    /**
     * Try to parse user mention.
     * On success, appends the human-readable username form of the mention to
     * the output, and returns true.
     * On failure, return false.
     */
    private boolean parseUserMention(String userID) {
        String mentionName = (String) inputMentions.get(userID);

        if (mentionName != null) {
            return addMentionPart("@" + mentionName);
        }

        if (!isValidID(userID)) return false;
        
        return addMentionPart("@unknown");
    }

    private boolean parseChannelMention(String channelID) {
        Account acc = Accounts.getActive();

        try {
            long id = Long.parseLong(channelID);
            Channel channel = acc.channelCache.getChannelByID(0, id);

            if (channel != null) {
                String channelName = channel.getNameForMention();
                return addMentionPart(channelName);
            }
        }
        catch (NumberFormatException e) {
            return false;
        }

        if (!isValidID(channelID)) return false;

        return addMentionPart("#unknown");
    }

    /**
     * Try to parse a custom emoji mention. emojiContent is the tag content
     * without the leading < > or the "a:" prefix, i.e. "name:id".
     * On success, appends the :name: form of the emoji to the output, and
     * returns true. On failure, return false.
     */
    private boolean parseEmojiMention(String emojiContent) {
        int separatorIndex = emojiContent.indexOf(':');
        if (separatorIndex == -1) return false;

        String emojiName = emojiContent.substring(0, separatorIndex);
        String emojiID = emojiContent.substring(separatorIndex + 1);

        if (!isValidEmojiName(emojiName)) return false;
        if (!isValidID(emojiID)) return false;

        return addOutputPart(new RichTextEmojiPart(emojiID));
    }

    private boolean isValidEmojiName(String name) {
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!isValidEmojiCharacter(c)) return false;
        }

        return true;
    }

    private boolean isValidEmojiCharacter(char c) {
        return (c >= 'a' && c <= 'z') ||
            (c >= 'A' && c <= 'Z') ||
            (c >= '0' && c <= '9') ||
            c == '_';
    }

    private boolean isValidID(String id) {
        if (id.length() < 17) return false;

        try {
            Long.parseLong(id);
        }
        catch (NumberFormatException e) {
            return false;
        }

        return true;
    }
}