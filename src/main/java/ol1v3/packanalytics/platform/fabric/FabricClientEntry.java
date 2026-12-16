package ol1v3.packanalytics.platform.fabric;

//? fabric {
import ol1v3.packanalytics.PackAnalyticsClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PackAnalyticsClient.init();
    }
}
//?}
