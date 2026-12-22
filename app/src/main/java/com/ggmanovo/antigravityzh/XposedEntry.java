package com.ggmanovo.antigravityzh;

import android.util.Log;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * libxposed API 102 entry point. LSPosed injects this class into processes in scope.list.
 */
public final class XposedEntry extends XposedModule {
    private static final String TAG = "AntigravityZh";
    private boolean installed;

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        log(Log.INFO, TAG, "module loaded in " + param.getProcessName());
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!ResourceLocalizer.TARGET_PACKAGE.equals(param.getPackageName())) {
            detach();
            return;
        }
        if (installed) {
            return;
        }
        installed = true;

        ResourceLocalizer.install(this);
        log(Log.INFO, TAG, "resource localization active in " + param.getPackageName());
        // Hooks remain registered after detaching from lifecycle callbacks.
        detach();
    }
}
