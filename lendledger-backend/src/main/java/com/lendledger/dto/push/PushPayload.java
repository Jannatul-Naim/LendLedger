package com.lendledger.dto.push;

/**
 * The JSON that is encrypted and sent to the browser. The service worker (sw.js)
 * reads these fields to show the system notification.
 *
 * @param url frontend route to open when the notification is clicked
 * @param tag notifications with the same tag replace each other instead of piling up
 */
public record PushPayload(String title, String body, String url, String tag) {
}
