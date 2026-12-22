package com.example.atalaia.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.atalaia.MainActivity
import com.example.atalaia.R

class OccurrenceNotifier(
    private val context: Context
) {

    private val notificationManager =
        context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

    fun criarCanais() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val canalMonitoramento = NotificationChannel(
                ProximityConfig.MONITOR_CHANNEL_ID,
                "Monitoramento do Atalaia",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description =
                    "Indica que o Atalaia está acompanhando sua localização."

                enableVibration(false)
                setSound(null, null)
            }

            val canalAlertas = NotificationChannel(
                ProximityConfig.ALERT_CHANNEL_ID,
                "Ocorrências próximas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description =
                    "Alertas sobre ocorrências próximas da sua localização."

                enableVibration(true)
                vibrationPattern = longArrayOf(
                    0L, 500L, 250L, 500L
                )
            }

            notificationManager.createNotificationChannel(
                canalMonitoramento
            )

            notificationManager.createNotificationChannel(
                canalAlertas
            )
        }
    }

    fun criarNotificacaoMonitoramento(): Notification {

        val intent = Intent(
            context,
            MainActivity::class.java
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            7401,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(
            context,
            ProximityConfig.MONITOR_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_stat_atalaia)
            .setContentTitle("Atalaia ativo")
            .setContentText(
                "Monitorando ocorrências próximas da sua localização."
            )
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun notificarOcorrencia(
        ocorrenciaId: String,
        titulo: String,
        distanciaMetros: Float
    ) {

        val distanciaTexto = if (distanciaMetros < 1_000f) {
            "${distanciaMetros.toInt()} m"
        } else {
            String.format(
                java.util.Locale.getDefault(),
                "%.1f km",
                distanciaMetros / 1_000f
            )
        }

        val intent = Intent(
            context,
            MainActivity::class.java
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP

            putExtra(
                ProximityConfig.EXTRA_OCCURRENCE_ID,
                ocorrenciaId
            )
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            ocorrenciaId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val notificacao = NotificationCompat.Builder(
            context,
            ProximityConfig.ALERT_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_stat_atalaia)
            .setContentTitle("Ocorrência próxima!")
            .setContentText("$titulo — a $distanciaTexto de você.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "$titulo foi registrada a aproximadamente " +
                                "$distanciaTexto da sua localização."
                    )
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        val idNotificacao = ocorrenciaId.hashCode().let {
            if (it == ProximityConfig.FOREGROUND_NOTIFICATION_ID) {
                it + 1
            } else {
                it
            }
        }

        notificationManager.notify(
            idNotificacao,
            notificacao
        )
    }
}