package se.ev3scan

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renderar appens skärmar utan telefon, med riktiga EV3-värden (RealCaptures).
 * Körs med:  gradle recordRoborazziDebug --tests 'se.ev3scan.ScreenshotTest'
 * Bilderna hamnar i app/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ScreenshotTest {

    private fun chargingState(app: Application): UiState {
        val main = RealCaptures.dcMainDecoded()
        return UiState(
            conn = ConnState.CONNECTED,
            status = app.getString(R.string.st_connected),
            elmVersion = "ELM327V2.1",
            main = main,
            health = RealCaptures.dcHealthDecoded(),
            charger = RealCaptures.dcCharger(),
            vcmsOk = true,
            peakChargeKw = -(main.powerKw ?: 0.0),
        )
    }

    private fun shot(name: String) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ScannerViewModel(app)
        val s = chargingState(app)
        captureRoboImage("screenshots/$name.png") {
            Ev3Theme {
                Column {
                    Header(s, onDisconnect = {})
                    ConnectedScreen(vm, s)
                }
            }
        }
    }

    // Telefonstorlek (ungefär som en vanlig 6,4"-skärm)
    @Test @Config(qualifiers = "sv-w393dp-h851dp-xxhdpi")
    fun charging_sv() = shot("charging_sv")

    @Test @Config(qualifiers = "en-w393dp-h851dp-xxhdpi")
    fun charging_en() = shot("charging_en")

    // Hela batterifliken i en lång bild
    @Test @Config(qualifiers = "sv-w393dp-h2600dp-xxhdpi")
    fun charging_full_sv() = shot("charging_full_sv")

    @Test @Config(qualifiers = "en-w393dp-h2600dp-xxhdpi")
    fun charging_full_en() = shot("charging_full_en")
}
