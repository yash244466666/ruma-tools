package dev.ruma.tools;
import com.getcapacitor.BridgeActivity;
final class PreviewPlugins {
    static void register(BridgeActivity activity) {
        activity.registerPlugin(DiagnosticsPlugin.class);
        activity.registerPlugin(NetworkDiagnosticsPlugin.class);
        activity.registerPlugin(ForegroundGpsPlugin.class);
        activity.registerPlugin(ScopedFolderPlugin.class);
        activity.registerPlugin(ArMeasurePlugin.class);
    }
}
