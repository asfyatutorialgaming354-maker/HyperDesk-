package com.aazid.hyperdesk;

import android.app.Application;

import com.aazid.hyperdesk.crash.CrashHandler;

/**
 * Custom Application entry point that arms the global CrashHandler immediately
 * before any Activity, Service, or BroadcastReceiver is instantiated.
 */
public class HyperDeskApplication extends Application {

    @Override
    public void onCreate() {
        CrashHandler.install(this);
        super.onCreate();
    }
}
