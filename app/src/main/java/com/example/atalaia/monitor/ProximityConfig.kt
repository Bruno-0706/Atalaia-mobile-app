package com.example.atalaia.monitor

object ProximityConfig {

    // Distância máxima para gerar um alerta.
    const val RADIUS_METERS = 1_000f

    // Frequência desejada das atualizações de localização.
    const val LOCATION_INTERVAL_MS = 10_000L
    const val MIN_LOCATION_INTERVAL_MS = 5_000L
    const val MIN_DISTANCE_METERS = 20f

    // Ações do serviço.
    const val ACTION_START =
        "com.example.atalaia.monitor.START"

    // Canais de notificação.
    const val MONITOR_CHANNEL_ID = "atalaia_monitoring"
    const val ALERT_CHANNEL_ID = "atalaia_proximity_alerts"

    const val FOREGROUND_NOTIFICATION_ID = 7401

    const val EXTRA_OCCURRENCE_ID = "occurrence_id"

    // Persistência dos IDs já notificados.
    const val PREFERENCES_NAME = "atalaia_proximity_alerts"
    const val NOTIFIED_IDS_KEY = "notified_occurrences"
}