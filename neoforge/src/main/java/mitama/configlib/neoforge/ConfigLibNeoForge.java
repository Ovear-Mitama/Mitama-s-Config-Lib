package mitama.configlib.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** NeoForge entrypoint: 库本体没有事件逻辑，仅用于让加载器识别该模组。 */
@Mod(value = "mitama_configlib", dist = Dist.CLIENT)
public class ConfigLibNeoForge {
	public ConfigLibNeoForge(IEventBus modBus) {
	}
}
