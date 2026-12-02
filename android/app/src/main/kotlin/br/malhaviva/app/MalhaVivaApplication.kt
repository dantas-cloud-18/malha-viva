package br.malhaviva.app

import android.app.Application
import br.malhaviva.core.data.net.ServerDiscovery
import br.malhaviva.feature.tracking.TrackingEnvironment
import br.malhaviva.feature.tracking.net.HttpBatchUploader
import br.malhaviva.feature.tracking.net.NetworkRouteProvider
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MalhaVivaApplication : Application() {
    @Inject lateinit var routes: NetworkRouteProvider

    @Inject lateinit var uploader: HttpBatchUploader

    @Inject lateinit var consent: LocationConsentStore

    @Inject lateinit var discovery: ServerDiscovery

    @Inject lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // O servico de rastreamento vive fora da UI e le o ambiente por aqui (veja TrackingEnvironment).
        TrackingEnvironment.routeProvider = routes
        TrackingEnvironment.uploader = uploader
        TrackingEnvironment.consent = consent
        // Descobre o servidor atual (Gist) antes do primeiro uso da API; se falhar, vale o ultimo endereco em cache.
        scope.launch {
            discovery.refresh()
            routes.prefetch()
        }
    }
}
