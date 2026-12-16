package ol1v3.packanalytics.config;

import ol1v3.packanalytics.PackAnalytics;
import toni.lib.config.ConfigBase;
import toni.lib.config.ConfigType;

/** config/packanalytics-common.toml, read and written by TxniLib's ConfigBase. */
public final class AllConfigs {
    private static CCommon common;

    private AllConfigs() {
    }

    public static CCommon common() {
        return common;
    }

    public static void register() {
        if (common == null) common = ConfigBase.register(PackAnalytics.MOD_ID, ConfigType.COMMON, CCommon::new);
    }
}
