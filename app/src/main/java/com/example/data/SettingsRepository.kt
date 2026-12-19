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
            steeringReturnSpeed = prefs.getFloat("ctrl_steer_return", 1.0f),
            pedalSensitivity = prefs.getFloat("ctrl_pedal_sens", 1.0f),
            cameraLookSensitivity = prefs.getFloat("ctrl_cam_sens", 1.0f),
            exhaustSmokeEnabled = prefs.getBoolean("ctrl_exhaust_smoke", true),
            transmissionMode = transMode,
            hudLayout = hudLayout
        )
    }

    fun saveControlSettings(settings: ControlSettings) {
        val ed = prefs.edit()
            .putString("ctrl_steer", settings.steeringMode.name)
            .putString("ctrl_pedal", settings.pedalMode.name)
            .putFloat("ctrl_sensitivity", settings.steeringSensitivity)
            .putFloat("ctrl_steer_return", settings.steeringReturnSpeed)
            .putFloat("ctrl_pedal_sens", settings.pedalSensitivity)
            .putFloat("ctrl_cam_sens", settings.cameraLookSensitivity)
            .putBoolean("ctrl_exhaust_smoke", settings.exhaustSmokeEnabled)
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
        prefs.getString("sel_route", "mx_sal_110_piedad") ?: "mx_sal_110_piedad"

    fun saveSelectedRouteId(id: String) {
        prefs.edit().putString("sel_route", id).apply()
    }

    fun loadCurrentCity(): String =
        prefs.getString("career_current_city", "Salamanca") ?: "Salamanca"

    fun saveCurrentCity(city: String) {
        prefs.edit().putString("career_current_city", city).apply()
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

    fun saveTripProgress(trip: SavedTripProgress) {
        prefs.edit()
            .putBoolean("trip_has_save", true)
            .putString("trip_route_id", trip.routeId)
            .putFloat("trip_dist", trip.distanceMeters)
            .putFloat("trip_world_x", trip.worldX)
            .putFloat("trip_world_y", trip.worldY)
            .putFloat("trip_world_z", trip.worldZ)
            .putFloat("trip_truck_yaw", trip.truckHeadingRad)
            .putFloat("trip_trailer_yaw", trip.trailerHeadingRad)
            .putFloat("trip_lat", trip.lateralOffset)
            .putFloat("trip_fuel", trip.fuelPercent)
            .putFloat("trip_fatigue", trip.fatiguePercent)
            .putFloat("trip_damage", trip.damagePercent)
            .putFloat("trip_temp", trip.engineTempC)
            .putFloat("trip_air1", trip.primaryAirPsi)
            .putFloat("trip_air2", trip.secondaryAirPsi)
            .putFloat("trip_tod", trip.timeOfDay)
            .putString("trip_weather", trip.weatherMode.name)
            .putInt("trip_gear", trip.gear)
            .putFloat("trip_odo", trip.odometerMeters)
            .putLong("trip_saved_at", trip.savedAtEpochMs)
            .apply()
    }

    fun loadSavedTrip(): SavedTripProgress? {
        if (!prefs.getBoolean("trip_has_save", false)) return null
        val routeId = prefs.getString("trip_route_id", null) ?: return null
        val weatherName = prefs.getString("trip_weather", WeatherMode.AUTO_DYNAMIC.name)
        val weather = runCatching { WeatherMode.valueOf(weatherName ?: "") }
            .getOrDefault(WeatherMode.AUTO_DYNAMIC)
        return SavedTripProgress(
            routeId = routeId,
            distanceMeters = prefs.getFloat("trip_dist", 16f),
            worldX = prefs.getFloat("trip_world_x", 0f),
            worldY = prefs.getFloat("trip_world_y", 0f),
            worldZ = prefs.getFloat("trip_world_z", 0f),
            truckHeadingRad = prefs.getFloat("trip_truck_yaw", 0f),
            trailerHeadingRad = prefs.getFloat("trip_trailer_yaw", 0f),
            lateralOffset = prefs.getFloat("trip_lat", 3.2f),
            fuelPercent = prefs.getFloat("trip_fuel", 94f),
            fatiguePercent = prefs.getFloat("trip_fatigue", 8f),
            damagePercent = prefs.getFloat("trip_damage", 0f),
            engineTempC = prefs.getFloat("trip_temp", 82f),
            primaryAirPsi = prefs.getFloat("trip_air1", 118f),
            secondaryAirPsi = prefs.getFloat("trip_air2", 118f),
            timeOfDay = prefs.getFloat("trip_tod", 0.35f),
            weatherMode = weather,
            gear = prefs.getInt("trip_gear", 1),
            odometerMeters = prefs.getFloat("trip_odo", 0f),
            savedAtEpochMs = prefs.getLong("trip_saved_at", 0L)
        )
    }

    fun clearSavedTrip() {
        prefs.edit().putBoolean("trip_has_save", false).apply()
    }

    fun loadLastMusicScanQuery(): String =
        prefs.getString("music_last_query", "bitchord") ?: "bitchord"

    fun saveLastMusicScanQuery(query: String) {
        prefs.edit().putString("music_last_query", query).apply()
    }
}

data class SavedTripProgress(
    val routeId: String,
    val distanceMeters: Float,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val truckHeadingRad: Float,
    val trailerHeadingRad: Float,
    val lateralOffset: Float,
    val fuelPercent: Float,
    val fatiguePercent: Float,
    val damagePercent: Float,
    val engineTempC: Float,
    val primaryAirPsi: Float,
    val secondaryAirPsi: Float,
    val timeOfDay: Float,
    val weatherMode: WeatherMode,
    val gear: Int,
    val odometerMeters: Float,
    val savedAtEpochMs: Long
)
