package live.mehiz.mpvkt.preferences

import android.os.Build
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import live.mehiz.mpvkt.preferences.preference.PreferenceStore
import live.mehiz.mpvkt.preferences.preference.getEnum
import live.mehiz.mpvkt.ui.theme.DarkMode

@Inject
@SingleIn(AppScope::class)
class AppearancePreferences(preferenceStore: PreferenceStore) {
  val darkMode = preferenceStore.getEnum("dark_mode", DarkMode.System)
  val materialYou = preferenceStore.getBoolean("material_you", Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
  val amoledMode = preferenceStore.getBoolean("amoled_mode", false)
  val expressiveBlur = preferenceStore.getBoolean("expressive_blur", true)
  val wavySeekbar = preferenceStore.getBoolean("wavy_seekbar", true)
}
