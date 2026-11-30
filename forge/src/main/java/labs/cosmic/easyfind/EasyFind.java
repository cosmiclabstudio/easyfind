package labs.cosmic.easyfind;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@SuppressWarnings({"deprecation", "removal"})
@Mod(Constants.MOD_ID)
public class EasyFind {
    public EasyFind() {
        EasyFindCommon.init();

        // client-only code lives in EasyFindClient
        if (FMLEnvironment.dist == Dist.CLIENT) {
            EasyFindClient.init(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
