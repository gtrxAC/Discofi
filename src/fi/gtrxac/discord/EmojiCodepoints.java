package fi.gtrxac.discord;

import fi.gtrxac.bluewap.Util;
import java.io.*;

/**
 * Loads the list of Unicode codepoints for the supported default emojis.
 */
public class EmojiCodepoints {
    public static final String[] list;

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

        list = codepoints;
    }
}