package me.Azz_9.screenshot_overhaul;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(Constants.MOD_ID)
public class ScreenshotOverhaul {

    public ScreenshotOverhaul(IEventBus eventBus) {

        // This method is invoked by the NeoForge mod loader when it is ready
        // to load your mod. You can access NeoForge and Common code in this
        // project.

        // Use NeoForge to bootstrap the Common mod.

		CommonClass.initKeyMappings();

		SoundsNeoForge.register(eventBus);

		eventBus.addListener(FMLClientSetupEvent.class, (event) -> CommonClass.init());
    }
}