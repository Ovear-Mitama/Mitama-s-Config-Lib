package mitama.configlib;

import net.minecraft.resources.ResourceLocation;

/** Shared library identity, loader-agnostic so both Fabric and NeoForge builds compile it. */
public final class ConfigLib {
	public static final String MOD_ID = "mitama-config-lib";

	private ConfigLib() {
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
