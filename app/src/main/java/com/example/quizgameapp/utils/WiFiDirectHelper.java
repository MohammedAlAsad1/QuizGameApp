package com.example.quizgameapp.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.wifi.p2p.WifiP2pConfig;
import android.net.wifi.p2p.WifiP2pDevice;
import android.net.wifi.p2p.WifiP2pDeviceList;
import android.net.wifi.p2p.WifiP2pManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class WiFiDirectHelper {
    private static final String TAG = "WiFiDirectHelper";

    private Context context;
    private WifiP2pManager manager;
    private WifiP2pManager.Channel channel;
    private BroadcastReceiver receiver;
    private IntentFilter intentFilter;

    private List<WifiP2pDevice> peers = new ArrayList<>();
    private WiFiDirectListener listener;

    public interface WiFiDirectListener {
        void onPeersAvailable(List<WifiP2pDevice> peers);
        void onConnectionSuccess();
        void onConnectionFailure(String error);
        void onDeviceDisconnected();
    }

    public WiFiDirectHelper(Context context, WiFiDirectListener listener) {
        this.context = context;
        this.listener = listener;

        manager = (WifiP2pManager) context.getSystemService(Context.WIFI_P2P_SERVICE);
        channel = manager.initialize(context, context.getMainLooper(), null);

        intentFilter = new IntentFilter();
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION);

        receiver = new WiFiDirectBroadcastReceiver();
    }

    public void registerReceiver() {
        context.registerReceiver(receiver, intentFilter);
    }

    public void unregisterReceiver() {
        try {
            context.unregisterReceiver(receiver);
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Receiver not registered", e);
        }
    }

    // إنشاء مجموعة (للمعلم)
    public void createGroup() {
        if (manager != null) {
            manager.createGroup(channel, new WifiP2pManager.ActionListener() {
                @Override
                public void onSuccess() {
                    Log.d(TAG, "Group created successfully");
                    listener.onConnectionSuccess();
                }

                @Override
                public void onFailure(int reason) {
                    Log.e(TAG, "Failed to create group: " + reason);
                    listener.onConnectionFailure("فشل إنشاء المجموعة");
                }
            });
        }
    }

    // البحث عن الأجهزة (للطلاب)
    public void discoverPeers() {
        if (manager != null) {
            manager.discoverPeers(channel, new WifiP2pManager.ActionListener() {
                @Override
                public void onSuccess() {
                    Log.d(TAG, "Discovery started");
                }

                @Override
                public void onFailure(int reason) {
                    Log.e(TAG, "Discovery failed: " + reason);
                    listener.onConnectionFailure("فشل البحث عن الأجهزة");
                }
            });
        }
    }

    // الاتصال بجهاز معين
    public void connectToDevice(WifiP2pDevice device) {
        WifiP2pConfig config = new WifiP2pConfig();
        config.deviceAddress = device.deviceAddress;
        config.groupOwnerIntent = 0;

        manager.connect(channel, config, new WifiP2pManager.ActionListener() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Connected to device");
                listener.onConnectionSuccess();
            }

            @Override
            public void onFailure(int reason) {
                Log.e(TAG, "Connection failed: " + reason);
                listener.onConnectionFailure("فشل الاتصال بالجهاز");
            }
        });
    }

    private class WiFiDirectBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();

            if (WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION.equals(action)) {
                int state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1);
                if (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                    Log.d(TAG, "WiFi Direct enabled");
                }
            } else if (WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION.equals(action)) {
                if (manager != null) {
                    manager.requestPeers(channel, peerList -> {
                        peers.clear();
                        peers.addAll(peerList.getDeviceList());
                        if (listener != null) {
                            listener.onPeersAvailable(peers);
                        }
                    });
                }
            } else if (WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION.equals(action)) {
                // التعامل مع تغيير حالة الاتصال
            }
        }
    }
}