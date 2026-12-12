package cl.duoc.gestionsolicitudes.viewmodel

import androidx.arch.core.executor.ArchTaskExecutor
import androidx.arch.core.executor.TaskExecutor
import cl.duoc.gestionsolicitudes.data.remote.ApiException
import cl.duoc.gestionsolicitudes.data.repository.IndicadoresRepository
import cl.duoc.gestionsolicitudes.model.Indicador
import cl.duoc.gestionsolicitudes.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class IndicadoresYQrViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // LiveData (QrViewModel) exige el hilo principal de Android: aquí se ejecuta todo directo
    @Before
    fun setUp() = ArchTaskExecutor.getInstance().setDelegate(object : TaskExecutor() {
        override fun executeOnDiskIO(runnable: Runnable) = runnable.run()
        override fun postToMainThread(runnable: Runnable) = runnable.run()
        override fun isMainThread() = true
    })

    @After
    fun tearDown() = ArchTaskExecutor.getInstance().setDelegate(null)

    @Test
    fun cargarMuestraLosIndicadoresYSoloLaFecha() {
        val repository = mockk<IndicadoresRepository>()
        val uf = Indicador("uf", "Unidad de fomento (UF)", 41405.45, "Pesos")
        coEvery { repository.obtenerIndicadores() } returns Result.success("2026-11-25T10:00:00.000Z" to listOf(uf))
        val vm = IndicadoresViewModel(repository)

        vm.cargar()

        assertEquals(listOf(uf), vm.uiState.value.indicadores)
        assertEquals("2026-11-25", vm.uiState.value.fecha)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun siLaApiExternaFallaSeMuestraElError() {
        val repository = mockk<IndicadoresRepository>()
        coEvery { repository.obtenerIndicadores() } returns Result.failure(ApiException(0, "Sin Internet"))
        val vm = IndicadoresViewModel(repository)

        vm.cargar()

        assertEquals("Sin Internet", vm.uiState.value.error)
        assertTrue(vm.uiState.value.indicadores.isEmpty())
    }

    @Test
    fun qrGuardaElCodigoSinEspaciosYSePuedeLimpiar() {
        val vm = QrViewModel()

        vm.onQrDetected(" SOL-1A2B3C4D ")
        assertEquals("SOL-1A2B3C4D", vm.qrResult.value?.content)

        vm.clearResult()
        assertNull(vm.qrResult.value)
    }
}
