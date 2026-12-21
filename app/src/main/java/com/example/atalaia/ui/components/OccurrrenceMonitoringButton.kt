package com.example.atalaia.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.atalaia.monitor.OccurrenceMonitoring

@Composable
fun OccurrenceMonitoringButton() {

    val context = LocalContext.current

    var ativo by rememberSaveable {
        mutableStateOf(
            OccurrenceMonitoring.isActive(context)
        )
    }

    fun iniciarMonitoramento() {

        val permissaoLocalizacao =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

        val permissaoNotificacao =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

        if (!permissaoLocalizacao) {
            Toast.makeText(
                context,
                "Permita o acesso à localização.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (!permissaoNotificacao ||
            !NotificationManagerCompat.from(context).areNotificationsEnabled()
        ) {
            Toast.makeText(
                context,
                "Permita as notificações para receber alertas.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            OccurrenceMonitoring.start(context)
            ativo = true
        } catch (erro: SecurityException) {
            Toast.makeText(
                context,
                "Não foi possível iniciar o monitoramento: ${erro.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val permissaoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissoes ->

        val localizacaoPermitida =
            permissoes[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissoes[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

        val notificacoesPermitidas =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    permissoes[Manifest.permission.POST_NOTIFICATIONS] == true ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

        if (localizacaoPermitida && notificacoesPermitidas) {
            iniciarMonitoramento()
        } else {
            Toast.makeText(
                context,
                "As permissões necessárias não foram concedidas.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Button(
        onClick = {

            if (ativo) {
                OccurrenceMonitoring.stop(context)
                ativo = false
            } else {

                val permissoes = buildList {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()

                permissaoLauncher.launch(permissoes)
            }
        }
    ) {

        Icon(
            imageVector = if (ativo) {
                Icons.Default.NotificationsActive
            } else {
                Icons.Default.NotificationsOff
            },
            contentDescription = null
        )

        Text(
            text = if (ativo) {
                "Desativar alertas próximos"
            } else {
                "Ativar alertas próximos"
            }
        )
    }
}