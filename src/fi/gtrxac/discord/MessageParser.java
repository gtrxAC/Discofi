package fi.gtrxac.discord;

import fi.gtrxac.bluewap.ui.*;
import fi.gtrxac.bluewap.*;
import fi.gtrxac.discord.core.model.*;
import cc.nnproject.json.*;
import java.util.Hashtable;
import java.io.*;
import javax.microedition.lcdui.Font;

/**
 * Parser for converting plaintext to RichTextItem.
 * 
 * Handles default (Unicode) emojis by default. If parseMentions is enabled, it
 * also parses Discord tags for user/channel mentions and custom emojis.
 * 
 * Markdown parsing is not yet implemented.
 */
public class MessageParser {
    private String inputContent;
    private Hashtable inputMentions;
    private RichTextItem outputRichText;

    private Font font;
    private boolean parseMentions;
    private boolean singleLine;
    private int readOffset;
    private StringBuffer waitingBuffer;
    private boolean mayHaveEmoji;

    public MessageParser(String text, Font font, boolean parseMentions, boolean singleLine) {
        inputContent = text;
        this.font = font;
        this.parseMentions = parseMentions;
        this.singleLine = singleLine;
        
        outputRichText = new RichTextItem();
        waitingBuffer = new StringBuffer();
        mayHaveEmoji = true;

        if (inputContent == null) {
            inputContent = "";
        }
    }

    public MessageParser(String text, boolean parseMentions, boolean singleLine) {
        this(text, Fonts.plain, parseMentions, singleLine);
    }

    public MessageParser(Message message, boolean singleLine) {
        this(message.content, true, singleLine);
        inputMentions = message.mentions;
    }

    public RichTextItem parse() {
        // Optimization: if the text doesn't change when changing charset to
        // ASCII, then it won't have Unicode emojis, so we don't have to do the
        // expensive Unicode emoji checks.
        byte[] utfBytes = Util.stringToBytes(inputContent, "UTF-8");
        String asciiStr = Util.bytesToString(utfBytes, "US_ASCII");

        if (asciiStr.equals(inputContent)) {
            mayHaveEmoji = false;
        }

        while (readOffset < inputContent.length()) {
            if (parseEmojiAndMoveCursor()) continue;
            
            char currentChar = inputContent.charAt(readOffset);

            if (currentChar == '\n') {
                if (singleLine) {
                    waitingBuffer.append(' ');
                }
                else {
                    addOutputPart(new RichTextNewlinePart(font));
                }
                readOffset++;
            }
            else if (parseMentions && currentChar == '@' && parseEveryoneHereMentionAndMoveCursor()) {
                continue;
            }
            else if (parseMentions && currentChar == '<' && parseMentionAndMoveCursor()) {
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

        outputRichText.addStringPart(waitingBuffer.toString(), font);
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

    private boolean parseEveryoneHereMentionAndMoveCursor() {
        return parseEveryoneHereMentionAndMoveCursor("everyone") ||
            parseEveryoneHereMentionAndMoveCursor("here");
    }

    private boolean parseEveryoneHereMentionAndMoveCursor(String which) {
        String after = inputContent.substring(readOffset + 1);

        if (after.startsWith(which)) {
            addMentionPart("@" + which);
            readOffset += 1 + which.length();
            return true;
        }
        return false;
    }

    /**
     * See if any of the supported default emojis are at the cursor.
     */
    private boolean parseEmojiAndMoveCursor() {
        if (!mayHaveEmoji) return false;

        // We are going in opposite order so that flags are detected as
        // themselves rather than the regional indicators that they consist of,
        // because the regional indicators come first in the emoji list.

        String[] list = EmojiCodepoints.list;
        String checkString = inputContent.substring(readOffset);
        
        for (int i = list.length - 1; i >= 0; i--) {
            if (checkString.startsWith(list[i])) {
                String id = Integer.toString(i);
                addOutputPart(new RichTextEmojiPart(id));

                readOffset += list[i].length();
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