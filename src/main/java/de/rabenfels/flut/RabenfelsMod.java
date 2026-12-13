package de.rabenfels.flut;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(RabenfelsMod.MODID)
public class RabenfelsMod {
    public static final String MODID = "rabenfels";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RabenfelsMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, TsunamiConfig.SPEC, "rabenfels-tsunami.toml");
    }
}
