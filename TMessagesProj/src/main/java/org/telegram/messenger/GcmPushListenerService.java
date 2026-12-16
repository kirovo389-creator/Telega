/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.messenger;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class GcmPushListenerService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(RemoteMessage message) {
        Map<String, String> data = message.getData();
        String payload = data.get("p");
        if (payload == null || payload.isEmpty()) {
            return;
        }
        PushListenerController.processRemoteMessage(PushListenerController.PUSH_TYPE_FIREBASE,
                payload, message.getSentTime());
    }

    @Override
    public void onDeletedMessages() {
        // FCM dropped queued pushes. Fetch the authoritative account differences;
        // the normal notification pipeline still applies channel and mute settings.
        PushListenerController.recoverMissedPushes();
    }

    @Override
    public void onNewToken(@NonNull String token) {
        AndroidUtilities.runOnUIThread(() -> {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d("Refreshed FCM token");
            }
            ApplicationLoader.postInitApplication();
            PushListenerController.sendRegistrationToServer(PushListenerController.PUSH_TYPE_FIREBASE, token);
        });
    }
}
