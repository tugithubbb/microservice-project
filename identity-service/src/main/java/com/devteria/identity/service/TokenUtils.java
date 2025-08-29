package com.devteria.identity.service;



import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
@Component
public class TokenUtils {
    public static String hashDeviceInfo(String deviceInfo) throws NoSuchAlgorithmException {
        // Tạo một instance của SHA-256 MessageDigest
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        // Chuyển đổi chuỗi deviceInfo thành mảng byte
        byte[] hashBytes = digest.digest(deviceInfo.getBytes());

        // Mã hóa mảng byte thành chuỗi Base64
        return Base64.getEncoder().encodeToString(hashBytes);
    }
}
