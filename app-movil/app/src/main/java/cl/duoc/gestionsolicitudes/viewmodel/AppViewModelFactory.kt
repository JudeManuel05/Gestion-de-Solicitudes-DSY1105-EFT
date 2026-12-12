package cl.duoc.gestionsolicitudes.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.gestionsolicitudes.data.local.AppDatabase
import cl.duoc.gestionsolicitudes.data.local.SesionDataStore
import cl.duoc.gestionsolicitudes.data.remote.RetrofitService
import cl.duoc.gestionsolicitudes.data.repository.IndicadoresRepository
import cl.duoc.gestionsolicitudes.data.repository.SolicitudRepository
import cl.duoc.gestionsolicitudes.data.repository.UsuarioRepository
import cl.duoc.gestionsolicitudes.utils.NotificationHelper

/**
 * Fábrica de ViewModels: aquí se "arman" las dependencias reales
 * (Retrofit / Room / DataStore -> Repository -> ViewModel). En las pruebas se usan mocks en su lugar.
 */
fun appViewModelFactory(app: Application): ViewModelProvider.Factory = viewModelFactory {
    initializer { LoginViewModel(UsuarioRepository(RetrofitService.usuarioApi), SesionDataStore(app)) }
    initializer { RegistroViewModel(UsuarioRepository(RetrofitService.usuarioApi)) }
    initializer { RecuperarViewModel(UsuarioRepository(RetrofitService.usuarioApi)) }
    initializer { PerfilViewModel(UsuarioRepository(RetrofitService.usuarioApi)) }
    initializer {
        SolicitudViewModel(
            SolicitudRepository(RetrofitService.solicitudApi, AppDatabase.obtener(app).solicitudDao()),
            UsuarioRepository(RetrofitService.usuarioApi)
        ) { titulo, mensaje ->
            NotificationHelper.mostrar(app, titulo, mensaje)
        }
    }
    initializer { IndicadoresViewModel(IndicadoresRepository(RetrofitService.indicadoresApi)) }
    initializer { QrViewModel() }
}
