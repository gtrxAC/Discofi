package fi.gtrxac.discord;

import fi.gtrxac.bluewap.Util;
import java.io.*;
import cc.nnproject.json.*;

/**
 * Loads the list of Unicode codepoints for the supported default emojis.
 */
public class EmojiCodepoints {
    public static final String[] list;

    static {
		InputStream is = null;
        String[] codepoints = null;
        
        try {
            is = new Object().getClass().getResourceAsStream("/e.json");

            byte[] codepointsBytes = Util.readBytes(is);
            String codepointsString = Util.bytesToString(codepointsBytes);
            codepointsBytes = null;
            JSONArray codepointsJson = JSON.getArray(codepointsString);
            codepointsString = null;

            codepoints = new String[codepointsJson.size()];
            codepointsJson.copyInto(codepoints);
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