package com.example.atalaia.monitor

import android.Manifest
import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.atalaia.data.fb.FBOcorrencia
import com.example.atalaia.domain.Ocorrencia
import com.example.atalaia.domain.toOcorrencia
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

class OccurrenceAlertService : Service() {

    companion object {
        private const val TAG = "OccurrenceAlertService"
        private const val SERVICE_PREFS = "atalaia_monitor_service"
        private const val KEY_ACTIVE = "monitoring_active"
    }

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private val firestore by lazy {
        FirebaseFirestore.getInstance()
    }

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    private lateinit var notifier: OccurrenceNotifier

    private var userId: String? = null
    private var ultimaLocalizacao: Location? = null

    private var occurrenceRegistration: ListenerRegistration? = null

    private var authListenerRegistered = false

    private var snapshotInicialRecebido = false
    private var monitoramentoIniciado = false

    private val ocorrenciasNovas =
        mutableMapOf<String, Ocorrencia>()

    private val idsNotificados =
        mutableSetOf<String>()

    private val authStateListener =
        FirebaseAuth.AuthStateListener { firebaseAuth ->

            if (firebaseAuth.currentUser?.uid != userId) {
                Log.i(TAG, "Usuário deslogado ou alterado. Encerrando monitoramento.")
                stopSelf()
            }
        }

    private val locationCallback = object : LocationCallback() {

        override fun onLocationResult(result: LocationResult) {
            val novaLocalizacao = result.lastLocation ?: return

            ultimaLocalizacao = novaLocalizacao

            verificarOcorrenciasProximas()
        }
    }

    override fun onCreate() {
        super.onCreate()

        notifier = OccurrenceNotifier(this)
        notifier.criarCanais()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (!possuiPermissaoLocalizacao()) {
            Log.e(TAG, "Permissão de localização não concedida.")
            stopSelf()
            return START_NOT_STICKY
        }

        userId = auth.currentUser?.uid

        if (userId == null) {
            Log.e(TAG, "Não existe usuário autenticado.")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            Log.e(TAG, "Notificações desativadas.")
            stopSelf()
            return START_NOT_STICKY
        }

        // Inicia imediatamente como serviço de primeiro plano.
        val notificacao = notifier.criarNotificacaoMonitoramento()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                ProximityConfig.FOREGROUND_NOTIFICATION_ID,
                notificacao,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(
                ProximityConfig.FOREGROUND_NOTIFICATION_ID,
                notificacao
            )
        }

        getSharedPreferences(
            SERVICE_PREFS,
            MODE_PRIVATE
        ).edit()
            .putBoolean(KEY_ACTIVE, true)
            .apply()

        carregarIdsNotificados()

        if (!authListenerRegistered) {
            auth.addAuthStateListener(authStateListener)
            authListenerRegistered = true
        }

        if (!monitoramentoIniciado) {
            monitoramentoIniciado = true

            iniciarAtualizacoesLocalizacao()
            observarOcorrencias()
        }

        return START_STICKY
    }

    private fun possuiPermissaoLocalizacao(): Boolean {

        val precisa = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val aproximada = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return precisa || aproximada
    }

    @SuppressLint("MissingPermission")
    private fun iniciarAtualizacoesLocalizacao() {

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            ProximityConfig.LOCATION_INTERVAL_MS
        )
            .setMinUpdateIntervalMillis(
                ProximityConfig.MIN_LOCATION_INTERVAL_MS
            )
            .setMinUpdateDistanceMeters(
                ProximityConfig.MIN_DISTANCE_METERS
            )
            .build()

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper()
        ).addOnFailureListener { erro ->

            Log.e(
                TAG,
                "Falha ao iniciar atualizações de localização.",
                erro
            )

            stopSelf()
        }

        // Uma localização anterior pode permitir a primeira verificação
        // antes da chegada da primeira atualização contínua.
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->

                if (location != null) {
                    ultimaLocalizacao = location
                    verificarOcorrenciasProximas()
                }
            }
    }

    private fun observarOcorrencias() {

        snapshotInicialRecebido = false
        ocorrenciasNovas.clear()

        occurrenceRegistration = firestore
            .collection("ocorrencias")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshots, erro ->

                if (erro != null) {
                    Log.e(
                        TAG,
                        "Erro ao observar ocorrências.",
                        erro
                    )
                    return@addSnapshotListener
                }

                if (snapshots == null) return@addSnapshotListener

                // Esperamos um snapshot vindo do servidor.
                // O primeiro snapshot serve apenas como referência inicial.
                if (snapshots.metadata.isFromCache) {
                    return@addSnapshotListener
                }

                if (!snapshotInicialRecebido) {
                    snapshotInicialRecebido = true

                    Log.i(
                        TAG,
                        "Snapshot inicial recebido. Ocorrências antigas ignoradas."
                    )

                    return@addSnapshotListener
                }

                snapshots.documentChanges.forEach { change ->

                    val ocorrencia = change.document
                        .toObject(FBOcorrencia::class.java)
                        .toOcorrencia(change.document.id)

                    when (change.type) {

                        com.google.firebase.firestore.DocumentChange.Type.ADDED -> {

                            // Não notificar o usuário pelas próprias publicações.
                            if (ocorrencia.usuarioId != userId) {
                                ocorrenciasNovas[ocorrencia.id] = ocorrencia
                            }

                            verificarOcorrenciasProximas()
                        }

                        com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {

                            // Atualiza apenas ocorrências que já eram candidatas.
                            if (ocorrenciasNovas.containsKey(ocorrencia.id)) {
                                ocorrenciasNovas[ocorrencia.id] = ocorrencia
                                verificarOcorrenciasProximas()
                            }
                        }

                        com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                            ocorrenciasNovas.remove(ocorrencia.id)
                        }
                    }
                }
            }
    }

    private fun verificarOcorrenciasProximas() {

        val localizacao = ultimaLocalizacao ?: return

        val iterator = ocorrenciasNovas.iterator()

        while (iterator.hasNext()) {

            val entrada = iterator.next()
            val ocorrencia = entrada.value

            if (ocorrencia.id in idsNotificados) {
                iterator.remove()
                continue
            }

            val posicaoOcorrencia = ocorrencia.localizacao
                ?: continue

            val usuarioDaOcorrencia = ocorrencia.usuarioId

            if (usuarioDaOcorrencia == userId) {
                iterator.remove()
                continue
            }

            val resultadoDistancia = FloatArray(1)

            Location.distanceBetween(
                localizacao.latitude,
                localizacao.longitude,
                posicaoOcorrencia.latitude,
                posicaoOcorrencia.longitude,
                resultadoDistancia
            )

            val distancia = resultadoDistancia[0]

            if (distancia <= ProximityConfig.RADIUS_METERS) {

                notifier.notificarOcorrencia(
                    ocorrenciaId = ocorrencia.id,
                    titulo = ocorrencia.titulo,
                    distanciaMetros = distancia
                )

                registrarIdNotificado(ocorrencia.id)

                iterator.remove()

                Log.i(
                    TAG,
                    "Alerta enviado para ${ocorrencia.id}, distância: $distancia metros."
                )
            }
        }
    }

    // --------------------------------------------------
    // PREVENÇÃO DE NOTIFICAÇÕES REPETIDAS
    // --------------------------------------------------

    private fun carregarIdsNotificados() {

        val preferencias = getSharedPreferences(
            "${ProximityConfig.PREFERENCES_NAME}_${userId}",
            MODE_PRIVATE
        )

        idsNotificados.clear()

        idsNotificados.addAll(
            preferencias.getStringSet(
                ProximityConfig.NOTIFIED_IDS_KEY,
                emptySet()
            ) ?: emptySet()
        )
    }

    private fun registrarIdNotificado(id: String) {

        idsNotificados.add(id)

        // Mantém um histórico limitado para evitar crescimento ilimitado.
        while (idsNotificados.size > 1_000) {
            val primeiro = idsNotificados.first()
            idsNotificados.remove(primeiro)
        }

        val preferencias = getSharedPreferences(
            "${ProximityConfig.PREFERENCES_NAME}_${userId}",
            MODE_PRIVATE
        )

        preferencias.edit()
            .putStringSet(
                ProximityConfig.NOTIFIED_IDS_KEY,
                HashSet(idsNotificados)
            )
            .apply()
    }

    override fun onDestroy() {
        super.onDestroy()

        occurrenceRegistration?.remove()
        occurrenceRegistration = null

        fusedLocationClient.removeLocationUpdates(locationCallback)

        if (authListenerRegistered) {
            auth.removeAuthStateListener(authStateListener)
            authListenerRegistered = false
        }

        getSharedPreferences(
            SERVICE_PREFS,
            MODE_PRIVATE
        ).edit()
            .putBoolean(KEY_ACTIVE, false)
            .apply()

        stopForeground(STOP_FOREGROUND_REMOVE)

        Log.i(TAG, "Monitoramento encerrado.")
    }

    override fun onBind(intent: Intent?): IBinder? = null
}