package com.example.quizgameapp.utils;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Log;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QRCodeHelper {
    private static final String TAG = "QRCodeHelper";

    // إنشاء باركود فريد لكل مجموعة
    public static String generateUniqueGroupCode() {
        // استخدام UUID فريد + طابع زمني
        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        long timestamp = System.currentTimeMillis();
        return "QUIZ_" + uniqueId + "_" + timestamp;
    }

    // إنشاء Bitmap للباركود من النص
    public static Bitmap generateQRCode(String text, int width, int height) {
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
            hints.put(EncodeHintType.MARGIN, 1);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, width, height, hints);

            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }

            return bitmap;

        } catch (WriterException e) {
            Log.e(TAG, "Error generating QR code", e);
            return null;
        }
    }

    // إنشاء بيانات المجموعة للباركود
    public static String createGroupData(String groupId, String teacherName, String wifiDirectInfo) {
        return String.format("QUIZ_GROUP://%s?teacher=%s&wifi=%s",
                groupId, teacherName, wifiDirectInfo);
    }

    // فك تشفير بيانات الباركود
    public static GroupData parseGroupData(String qrData) {
        if (qrData == null || !qrData.startsWith("QUIZ_GROUP://")) {
            return null;
        }

        try {
            String[] parts = qrData.substring(13).split("\\?");
            String groupId = parts[0];

            GroupData data = new GroupData();
            data.groupId = groupId;

            if (parts.length > 1) {
                String[] params = parts[1].split("&");
                for (String param : params) {
                    String[] kv = param.split("=");
                    if (kv.length == 2) {
                        if (kv[0].equals("teacher")) {
                            data.teacherName = kv[1];
                        } else if (kv[0].equals("wifi")) {
                            data.wifiDirectInfo = kv[1];
                        }
                    }
                }
            }

            return data;

        } catch (Exception e) {
            Log.e(TAG, "Error parsing QR data", e);
            return null;
        }
    }

    public static class GroupData {
        public String groupId;
        public String teacherName;
        public String wifiDirectInfo;
    }
}