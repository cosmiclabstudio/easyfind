package labs.cosmic.easyfind;

import labs.cosmic.easyfind.config.EasyConfig;

public class EasyFindCommon {
    public static void init() {
        EasyConfig.HANDLER.load();
    }
}
