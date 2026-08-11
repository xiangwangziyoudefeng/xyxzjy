package com.campus.market.vo;

/**
 * Stable object name plus the browser-facing URL returned after an image upload.
 */
public record ImageUploadVO(String objectName, String url) {
}
