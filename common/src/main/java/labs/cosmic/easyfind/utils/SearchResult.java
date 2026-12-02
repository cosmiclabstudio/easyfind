package labs.cosmic.easyfind.utils;

import com.mojang.blaze3d.platform.InputConstants;
import org.apache.commons.lang3.ArrayUtils;

public enum SearchResult {
    EXECUTE(new int[]{
        InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER});

    private final int[] keyCodes;

    SearchResult(final int[] keyCodes) {
        this.keyCodes = keyCodes;
    }

    public static SearchResult fromKeyCode(final int keyCode) {
        for (final SearchResult result : values()) {
            if (ArrayUtils.contains(result.keyCodes, keyCode)) {
                return result;
            }
        }
        return null;
    }
}
