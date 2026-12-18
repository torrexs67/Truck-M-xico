package com.example.data

import android.content.Context
import android.content.SharedPreferences

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("tracto_mexico_prefs", Context.MODE_PRIVATE)

    fun loadGraphicsSettings(): GraphicsSettings {
        val qualityName = prefs.getString("gfx_quality", GraphicsQuality.LOW_OPTIMIZED.name)
        val quality = runCatching { GraphicsQuality.valueOf(qualityName ?: "") }
            .getOrDefault(GraphicsQuality.LOW_OPTIMIZED)
        val orientName = prefs.getString("gfx_orientation", ScreenOrientationMode.LANDSCAPE.name)
        val orient = runCatching { ScreenOrientationMode.valueOf(orientName ?: "") }
            .getOrDefault(ScreenOrientationMode.LANDSCAPE)
        return GraphicsSettings(
            quality = quality,
            drawDistanceMeters = prefs.getFloat("gfx_draw_dist", quality.drawDistanceMeters),
            renderScale = prefs.getFloat("gfx_render_scale", quality.renderScale),
            targetFps = prefs.getInt("gfx_target_fps", 60),
            showFpsCounter = prefs.getBoolean("gfx_show_fps", true),
            dynamicWeatherEnabled = prefs.getBoolean("gfx_dyn_weather", true),
            orientationMode = orient,
            mirrorsEnabled = prefs.getBoolean("gfx_mirrors", true)
        )
    }

    fun saveGraphicsSettings(settings: GraphicsSettings) {
        prefs.edit()
            .putString("gfx_quality", settings.quality.name)
            .putFloat("gfx_draw_dist", settings.drawDistanceMeters)
            .putFloat("gfx_render_scale", settings.renderScale)
            .putInt("gfx_target_fps", settings.targetFps)
            .putBoolean("gfx_show_fps", settings.showFpsCounter)
            .putBoolean("gfx_dyn_weather", settings.dynamicWeatherEnabled)
            .putString("gfx_orientation", settings.orientationMode.name)
            .putBoolean("gfx_mirrors", settings.mirrorsEnabled)
            .apply()
    }

    private fun loadElemLayout(prefix: String): ControlElementLayout = ControlElementLayout(
        offsetX = prefs.getFloat("${prefix}_x", 0f),
        offsetY = prefs.getFloat("${prefix}_y", 0f),
        scale = prefs.getFloat("${prefix}_s", 1f).coerceIn(0.70f, 1.40f)
    )

    private fun saveElemLayout(ed: android.content.SharedPreferences.Editor, prefix: String, l: ControlElementLayout) {
        ed.putFloat("${prefix}_x", l.offsetX)
            .putFloat("${prefix}_y", l.offsetY)
            .putFloat("${prefix}_s", l.scale)
    }

    fun loadControlSettings(): ControlSettings {
        val steerName = prefs.getString("ctrl_steer", SteeringControlMode.VIRTUAL_WHEEL.name)
        val pedalName = prefs.getString("ctrl_pedal", PedalControlMode.SLIDING_PEDALS.name)
        val transName = prefs.getString("ctrl_trans_mode", null)
        val transMode = if (transName != null) {
            runCatching { TransmissionMode.valueOf(transName) }.getOrDefault(TransmissionMode.AUTOMATIC)
        } else {
            if (prefs.getBoolean("ctrl_auto_trans", true)) TransmissionMode.AUTOMATIC else TransmissionMode.MANUAL
        }
        val hudLayout = CustomHudLayout(
            steering = loadElemLayout("hud_steer"),
            switches = loadElemLayout("hud_sw"),
            gears = loadElemLayout("hud_gear"),
            pedals = loadElemLayout("hud_ped"),
            opacity = prefs.getFloat("hud_opacity", 0.92f).coerceIn(0.45f, 1.0f)
        )
        return ControlSettings(
            steeringMode = runCatching { SteeringControlMode.valueOf(steerName ?: "") }
                .getOrDefault(SteeringControlMode.VIRTUAL_WHEEL),
            pedalMode = runCatching { PedalControlMode.valueOf(pedalName ?: "") }
                .getOrDefault(PedalControlMode.SLIDING_PEDALS),
            steeringSensitivity = prefs.getFloat("ctrl_sensitivity", 1.0f),
            transmissionMode = transMode,
            hudLayout = hudLayout
        )
    }

    fun saveControlSettings(settings: ControlSettings) {
        val ed = prefs.edit()
            .putString("ctrl_steer", settings.steeringMode.name)
            .putString("ctrl_pedal", settings.pedalMode.name)
            .putFloat("ctrl_sensitivity", settings.steeringSensitivity)
            .putString("ctrl_trans_mode", settings.transmissionMode.name)
            .putFloat("hud_opacity", settings.hudLayout.opacity)
        saveElemLayout(ed, "hud_steer", settings.hudLayout.steering)
        saveElemLayout(ed, "hud_sw", settings.hudLayout.switches)
        saveElemLayout(ed, "hud_gear", settings.hudLayout.gears)
        saveElemLayout(ed, "hud_ped", settings.hudLayout.pedals)
        ed.apply()
    }

    fun loadAudioSettings(): AudioSettings = AudioSettings(
        engineVolume = prefs.getFloat("aud_engine", 0.85f),
        effectsVolume = prefs.getFloat("aud_effects", 0.90f),
        musicVolume = prefs.getFloat("aud_music", 0.75f)
    )

    fun saveAudioSettings(settings: AudioSettings) {
        prefs.edit()
            .putFloat("aud_engine", settings.engineVolume)
            .putFloat("aud_effects", settings.effectsVolume)
            .putFloat("aud_music", settings.musicVolume)
            .apply()
    }

    fun loadSelectedTruckId(): TruckModelId {
        val raw = prefs.getString("sel_truck", TruckModelId.KENVORT_W900L.name)
        return when (raw) {
            "KENWORTH_W900L" -> TruckModelId.KENVORT_W900L
            "PETERBILT_389" -> TruckModelId.PETERBILD_389
            "FREIGHTLINER_CASCADIA" -> TruckModelId.FREIGHLINER_CASCADIA
            else -> runCatching { TruckModelId.valueOf(raw ?: "") }.getOrDefault(TruckModelId.KENVORT_W900L)
        }
    }

    fun saveSelectedTruckId(id: TruckModelId) {
        prefs.edit().putString("sel_truck", id.name).apply()
    }

    fun loadSelectedLiveryId(): String =
        prefs.getString("sel_livery", "sonora_red") ?: "sonora_red"

    fun saveSelectedLiveryId(id: String) {
        prefs.edit().putString("sel_livery", id).apply()
    }

    fun loadSelectedTrailer(): TrailerType {
        val raw = prefs.getString("sel_trailer", TrailerType.DRY_VAN.name)
        return runCatching { TrailerType.valueOf(raw ?: "") }.getOrDefault(TrailerType.DRY_VAN)
    }

    fun saveSelectedTrailer(trailer: TrailerType) {
        prefs.edit().putString("sel_trailer", trailer.name).apply()
    }

    fun loadSelectedRouteId(): String =
        prefs.getString("sel_route", "mx_57d") ?: "mx_57d"

    fun saveSelectedRouteId(id: String) {
        prefs.edit().putString("sel_route", id).apply()
    }

    fun loadCareerStats(): CareerStats = CareerStats(
        totalKmDriven = prefs.getFloat("career_km", 0f),
        deliveriesCompleted = prefs.getInt("career_deliveries", 0),
        balanceMxn = prefs.getInt("career_mxn", 45000)
    )

    fun saveCareerStats(stats: CareerStats) {
        prefs.edit()
            .putFloat("career_km", stats.totalKmDriven)
            .putInt("career_deliveries", stats.deliveriesCompleted)
            .putInt("career_mxn", stats.balanceMxn)
            .apply()
    }
}
