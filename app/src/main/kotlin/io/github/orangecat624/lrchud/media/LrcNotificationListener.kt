// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.media

import android.service.notification.NotificationListenerService

/**
 * This service exists so Android can grant LrcHud access to active media sessions.
 *
 * LrcHud does not read notification content. Notification access is the prerequisite
 * for calling MediaSessionManager.getActiveSessions() from a third-party app.
 */
class LrcNotificationListener : NotificationListenerService()
