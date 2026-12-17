val channelId = "taskering_alarms_v2"
val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

val effectiveUri = if (!soundUri.isNullOrEmpty()) {
    Uri.parse(soundUri)
} else {
    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
}

if (notificationManager.getNotificationChannel(channelId) == null) {
    val audioAttributes = android.media.AudioAttributes.Builder()
        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    val channel = NotificationChannel(
        channelId,
        channelName,
        NotificationManager.IMPORTANCE_HIGH
    ).apply {
        description = channelDesc
        setSound(effectiveUri, audioAttributes)
        enableVibration(true)
    }
    notificationManager.createNotificationChannel(channel)
}

val notification = NotificationCompat.Builder(context, channelId)
    .setSmallIcon(R.drawable.ic_notification_taskering)
    .setContentTitle("Taskering")
    .setContentText(title)
    .setPriority(NotificationCompat.PRIORITY_MAX)
    .setCategory(NotificationCompat.CATEGORY_ALARM)
    .setContentIntent(openAppPendingIntent)
    .setFullScreenIntent(fullScreenPendingIntent, true)
    .addAction(android.R.drawable.ic_menu_send, completeText, completePendingIntent)
    .addAction(android.R.drawable.ic_menu_close_clear_cancel, dismissText, dismissPendingIntent)
    .setAutoCancel(true)
    .build()

notificationManager.notify(alarmId, notification)
