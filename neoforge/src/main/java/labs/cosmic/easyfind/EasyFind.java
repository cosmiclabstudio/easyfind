package labs.cosmic.easyfind;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class EasyFind {
    public EasyFind(IEventBus modEventBus, ModContainer container) {
        EasyFindCommon.init();

        // client-only code lives in EasyFindClient
        if (FMLEnvironment.dist == Dist.CLIENT) {
            EasyFindClient.init(modEventBus, container);
        }
    }
}
