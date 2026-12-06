package com.aazid.hyperdesk.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Android 14 / Android 15 (API 34-35) BroadcastReceiver compatibility helper.
 *
 * Ensures protected system broadcasts (delivered by system_server UID 1000) use
 * RECEIVER_NOT_EXPORTED to satisfy targetSdk 35 security rules without spoofing risks,
 * separates non-protected external broadcasts with RECEIVER_EXPORTED, tracks registration
 * state to prevent duplicate-register or receiver-not-registered crashes, and guards
 * against OEM/HyperOS 3 SecurityExceptions.
 */
public final class ReceiverCompat {

    private static final String TAG = "HyperDeskReceiverCompat";
    private static final Set<BroadcastReceiver> REGISTERED_RECEIVERS =
            Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private ReceiverCompat() {
    }

    /**
     * Registers a receiver exclusively for protected Android system broadcasts
     * (e.g., ACTION_BATTERY_CHANGED, BluetoothAdapter.ACTION_STATE_CHANGED,
     * ACTION_PACKAGE_ADDED / REMOVED / CHANGED / REPLACED).
     */
    public static boolean registerProtectedSystemReceiver(
            Context context,
            BroadcastReceiver receiver,
            IntentFilter filter) {
        if (context == null || receiver == null || filter == null) return false;
        if (REGISTERED_RECEIVERS.contains(receiver)) {
            return true;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.registerReceiver(
                        context,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_NOT_EXPORTED
                );
            } else {
                context.registerReceiver(receiver, filter);
            }
            REGISTERED_RECEIVERS.add(receiver);
            return true;
        } catch (SecurityException se) {
            Log.w(TAG, "System receiver fallback to RECEIVER_EXPORTED: " + se.getMessage());
            try {
                ContextCompat.registerReceiver(
                        context,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_EXPORTED
                );
                REGISTERED_RECEIVERS.add(receiver);
                return true;
            } catch (Throwable t) {
                Log.e(TAG, "Failed to register protected system receiver", t);
                return false;
            }
        } catch (Throwable t) {
            Log.e(TAG, "Unexpected error registering protected system receiver", t);
            return false;
        }
    }

    /**
     * Registers a receiver for non-protected or OEM/external broadcasts
     * (e.g., android.media.VOLUME_CHANGED_ACTION) separated from system broadcasts.
     */
    public static boolean registerExternalReceiver(
            Context context,
            BroadcastReceiver receiver,
            IntentFilter filter) {
        if (context == null || receiver == null || filter == null) return false;
        if (REGISTERED_RECEIVERS.contains(receiver)) {
            return true;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.registerReceiver(
                        context,
                        receiver,
                        filter,
                        ContextCompat.RECEIVER_EXPORTED
                );
            } else {
                context.registerReceiver(receiver, filter);
            }
            REGISTERED_RECEIVERS.add(receiver);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "External broadcast receiver blocked or unavailable on this OS: " + t.getMessage());
            return false;
        }
    }

    /**
     * Safely unregisters a BroadcastReceiver if currently tracked/registered.
     */
    public static void unregisterSafely(Context context, BroadcastReceiver receiver) {
        if (context == null || receiver == null) return;
        REGISTERED_RECEIVERS.remove(receiver);
        try {
            context.unregisterReceiver(receiver);
        } catch (IllegalArgumentException ignored) {
            // Receiver was already unregistered or never registered
        } catch (Throwable t) {
            Log.w(TAG, "Safe unregister ignored exception: " + t.getMessage());
        }
    }

    /**
     * Safely reads a sticky system broadcast (such as Intent.ACTION_BATTERY_CHANGED)
     * without throwing SecurityException or IllegalStateException on Android 15.
     */
    public static Intent readStickyBroadcast(Context context, String action) {
        if (context == null || action == null) return null;
        try {
            IntentFilter filter = new IntentFilter(action);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return context.registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED);
            }
            return context.registerReceiver(null, filter);
        } catch (Throwable t) {
            try {
                return context.registerReceiver(null, new IntentFilter(action));
            } catch (Throwable ignored) {
                return null;
            }
        }
    }
}
