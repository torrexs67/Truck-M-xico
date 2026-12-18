package com.example.data

import androidx.compose.ui.graphics.Color

enum class TruckModelId {
    KENVORT_W900L,
    PETERBILD_389,
    FREIGHLINER_CASCADIA,
    INTERNACIONAL_LONESTAR,
    MACKO_ANTHEM
}

data class AmericanTruckSpec(
    val id: TruckModelId,
    val name: String,
    val nickname: String,
    val description: String,
    val horsePower: Int,
    val torqueLbFt: Int,
    val gearCount: Int,
    val sleeperLengthInches: Int,
    val chassisMassKg: Float,
    val fuelCapacityLiters: Float,
    val maxSpeedKmh: Float,
    val hoodStyle: HoodStyle
)

enum class HoodStyle {
    CLASSIC_SQUARE,
    LONG_NOSE_389,
    AERO_SLOPED,
    RETRO_LONESTAR,
    CHISELED_MACKO
}

enum class TrailerType(
    val title: String,
    val cargoDescription: String,
    val cargoMassKg: Float,
    val payoutMultiplier: Float
) {
    DRY_VAN(
        title = "Caja Seca 53'",
        cargoDescription = "Autopartes y Electrónica",
        cargoMassKg = 20500f,
        payoutMultiplier = 1.0f
    ),
    REEFER(
        title = "Termo Refrigerado",
        cargoDescription = "Aguacate y Carga Fría",
        cargoMassKg = 23500f,
        payoutMultiplier = 1.18f
    ),
    TANKER(
        title = "Pipa Cisterna",
        cargoDescription = "Combustible Diésel",
        cargoMassKg = 26500f,
        payoutMultiplier = 1.28f
    ),
    FLATBED(
        title = "Plataforma Pesada",
        cargoDescription = "Vigas de Acero y Bobinas",
        cargoMassKg = 29500f,
        payoutMultiplier = 1.40f
    ),
    LOWBOY(
        title = "Cama Baja Maquinaria",
        cargoDescription = "Excavadora Industrial",
        cargoMassKg = 34500f,
        payoutMultiplier = 1.60f
    )
}

data class TruckPaintLivery(
    val id: String,
    val name: String,
    val primaryColor: Color,
    val accentColor: Color,
    val rgbPrimary: FloatArray,
    val rgbAccent: FloatArray
)

enum class MexicoBiome(val label: String) {
    ALTIPLANO("Altiplano Central"),
    SIERRA_MADRE("Sierra Madre Occidental"),
    SELVA_NIEBLA("Cumbres y Selva"),
    DESIERTO_SONORA("Desierto de Sonora"),
    CANON_NORTE("Cañón del Norte")
}

data class MexicoRoute(
    val id: String,
    val highwayCode: String,
    val originCity: String,
    val destinationCity: String,
    val routeTitle: String,
    val description: String,
    val realWorldKm: Int,
    val simulatedLengthMeters: Float,
    val biome: MexicoBiome,
    val difficultyLabel: String,
    val maxGradePercent: Int,
    val tollBoothCount: Int,
    val basePayoutMxn: Int,
    val defaultWeather: WeatherMode,
    val startMapX: Float,
    val startMapY: Float,
    val endMapX: Float,
    val endMapY: Float
)

enum class WeatherMode(val label: String) {
    AUTO_DYNAMIC("Clima Dinámico"),
    CLEAR_SUNNY("Soleado"),
    SUNSET_NIGHT("Noche / Atardecer"),
    RAIN_STORM("Tormenta y Lluvia"),
    MOUNTAIN_FOG("Neblina Densa")
}

enum class CameraMode(val label: String) {
    CAB_DRIVER("Cabina 3D"),
    CAB_SLEEPER("Camarote"),
    EXTERIOR_CHASE("Exterior"),
    FREE_ORBIT("Cámara Libre"),
    WHEEL_CAM("Rueda / Lateral")
}

enum class ScreenOrientationMode(val label: String) {
    LANDSCAPE("Horizontal"),
    PORTRAIT("Vertical"),
    AUTO("Automático")
}

enum class SteeringControlMode(val label: String, val description: String) {
    VIRTUAL_WHEEL("Volante Virtual", "Gira el volante táctil con retorno realista"),
    TOUCH_ARROWS("Flechas Táctiles", "Botones de precisión izquierda y derecha"),
    STEERING_SLIDER("Deslizador", "Barra horizontal de dirección directa")
}

enum class PedalControlMode(val label: String, val description: String) {
    SLIDING_PEDALS("Pedales Deslizantes", "Desliza verticalmente acelerador y freno de aire"),
    COMBINED_SLIDER("Pedal Único Deslizante", "Un solo deslizador: arriba acelera, abajo frena"),
    CLASSIC_BUTTONS("Pedales Big Rigs", "Pedales metálicos clásicos de presión progresiva")
}

enum class TransmissionMode(val label: String, val description: String) {
    AUTOMATIC("Automática", "Cambios automáticos 1–18 según RPM"),
    MANUAL("Manual", "Cambios manuales con botones (+ / - / R)"),
    MANUAL_CLUTCH("Manual + Embrague", "Requiere pisar el pedal de embrague para meter cambio")
}

enum class GraphicsQuality(
    val label: String,
    val drawDistanceMeters: Float,
    val renderScale: Float,
    val propDensity: Int,
    val rainParticles: Int,
    val trafficCount: Int,
    val shaderTier: Int,
    val mirrorResolution: Int
) {
    LOW_OPTIMIZED("1 GB RAM (60 FPS Estable)", 215f, 0.78f, 1, 35, 6, 0, 96),
    MEDIUM("2 GB RAM (Realista)", 330f, 0.90f, 2, 90, 10, 1, 144),
    HIGH("Alto Detalle (Ultra Realista)", 460f, 1.0f, 3, 145, 14, 2, 192)
}

data class GraphicsSettings(
    val quality: GraphicsQuality = GraphicsQuality.LOW_OPTIMIZED,
    val drawDistanceMeters: Float = 215f,
    val renderScale: Float = 0.78f,
    val targetFps: Int = 60,
    val showFpsCounter: Boolean = true,
    val dynamicWeatherEnabled: Boolean = true,
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.LANDSCAPE,
    val mirrorsEnabled: Boolean = true
)

data class ControlElementLayout(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1.0f
)

data class CustomHudLayout(
    val steering: ControlElementLayout = ControlElementLayout(),
    val switches: ControlElementLayout = ControlElementLayout(),
    val gears: ControlElementLayout = ControlElementLayout(),
    val pedals: ControlElementLayout = ControlElementLayout(),
    val opacity: Float = 0.92f
)

data class ControlSettings(
    val steeringMode: SteeringControlMode = SteeringControlMode.VIRTUAL_WHEEL,
    val pedalMode: PedalControlMode = PedalControlMode.SLIDING_PEDALS,
    val steeringSensitivity: Float = 1.0f,
    val transmissionMode: TransmissionMode = TransmissionMode.AUTOMATIC,
    val hudLayout: CustomHudLayout = CustomHudLayout()
)

data class AudioSettings(
    val engineVolume: Float = 0.85f,
    val effectsVolume: Float = 0.90f,
    val musicVolume: Float = 0.75f
)

data class CareerStats(
    val totalKmDriven: Float = 0f,
    val deliveriesCompleted: Int = 0,
    val balanceMxn: Int = 45000
)

data class Mp3Track(
    val id: String,
    val filePath: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val isRemoteStream: Boolean = false
)

object TruckCatalog {
    val trucks = listOf(
        AmericanTruckSpec(
            id = TruckModelId.KENVORT_W900L,
            name = "Kenvort W900L",
            nickname = "El Patrón Clásico",
            description = "Cofre cuadrado clásico, escapes cromados gemelos y camarote AeroCab de 72\". Equilibrio puro en la Carr. 57.",
            horsePower = 625,
            torqueLbFt = 2100,
            gearCount = 18,
            sleeperLengthInches = 72,
            chassisMassKg = 9200f,
            fuelCapacityLiters = 1100f,
            maxSpeedKmh = 132f,
            hoodStyle = HoodStyle.CLASSIC_SQUARE
        ),
        AmericanTruckSpec(
            id = TruckModelId.PETERBILD_389,
            name = "Peterbild 389",
            nickname = "Rey de la Velocidad",
            description = "Cofre extralargo de aluminio, faros clásicos en vainas cromadas y motor V8 modificado de máxima velocidad.",
            horsePower = 685,
            torqueLbFt = 2220,
            gearCount = 18,
            sleeperLengthInches = 78,
            chassisMassKg = 8950f,
            fuelCapacityLiters = 1050f,
            maxSpeedKmh = 142f,
            hoodStyle = HoodStyle.LONG_NOSE_389
        ),
        AmericanTruckSpec(
            id = TruckModelId.FREIGHLINER_CASCADIA,
            name = "Freighliner Cascadia",
            nickname = "Sierra Eco-Aero",
            description = "Cabina alta Condo con faldones aerodinámicos y escape oculto; gran rendimiento de diésel y manejo ligero.",
            horsePower = 485,
            torqueLbFt = 1650,
            gearCount = 12,
            sleeperLengthInches = 72,
            chassisMassKg = 8200f,
            fuelCapacityLiters = 950f,
            maxSpeedKmh = 118f,
            hoodStyle = HoodStyle.AERO_SLOPED
        ),
        AmericanTruckSpec(
            id = TruckModelId.INTERNACIONAL_LONESTAR,
            name = "Internacional Lonestar",
            nickname = "Águila del Norte",
            description = "Parrilla retro inclinada estilo Art-Deco, salpicaderas esculpidas y respuesta ágil para autopistas rápidas.",
            horsePower = 560,
            torqueLbFt = 1880,
            gearCount = 18,
            sleeperLengthInches = 73,
            chassisMassKg = 8850f,
            fuelCapacityLiters = 1020f,
            maxSpeedKmh = 126f,
            hoodStyle = HoodStyle.RETRO_LONESTAR
        ),
        AmericanTruckSpec(
            id = TruckModelId.MACKO_ANTHEM,
            name = "Macko Anthem",
            nickname = "Bestia de Carga",
            description = "Motor heavy-haul de torque brutal (730 HP) y defensa reforzada para subir la Sierra Madre con carga máxima.",
            horsePower = 730,
            torqueLbFt = 2500,
            gearCount = 16,
            sleeperLengthInches = 70,
            chassisMassKg = 9450f,
            fuelCapacityLiters = 1150f,
            maxSpeedKmh = 112f,
            hoodStyle = HoodStyle.CHISELED_MACKO
        )
    )

    val liveries = listOf(
        TruckPaintLivery(
            id = "sonora_red",
            name = "Rojo Sonora",
            primaryColor = Color(0xFFD93829),
            accentColor = Color(0xFFF59E0B),
            rgbPrimary = floatArrayOf(0.85f, 0.22f, 0.16f),
            rgbAccent = floatArrayOf(0.96f, 0.62f, 0.04f)
        ),
        TruckPaintLivery(
            id = "pacific_blue",
            name = "Azul Pacífico",
            primaryColor = Color(0xFF1D64D8),
            accentColor = Color(0xFFE2E8F0),
            rgbPrimary = floatArrayOf(0.11f, 0.39f, 0.85f),
            rgbAccent = floatArrayOf(0.89f, 0.91f, 0.94f)
        ),
        TruckPaintLivery(
            id = "amber_gold",
            name = "Ámbar Federal",
            primaryColor = Color(0xFFE07A00),
            accentColor = Color(0xFF1E293B),
            rgbPrimary = floatArrayOf(0.88f, 0.48f, 0.02f),
            rgbAccent = floatArrayOf(0.14f, 0.18f, 0.24f)
        ),
        TruckPaintLivery(
            id = "obsidian_black",
            name = "Negro Obsidiana",
            primaryColor = Color(0xFF1E242E),
            accentColor = Color(0xFFF59E0B),
            rgbPrimary = floatArrayOf(0.15f, 0.18f, 0.23f),
            rgbAccent = floatArrayOf(0.96f, 0.62f, 0.04f)
        ),
        TruckPaintLivery(
            id = "sierra_green",
            name = "Verde Sierra",
            primaryColor = Color(0xFF147D58),
            accentColor = Color(0xFFFDE68A),
            rgbPrimary = floatArrayOf(0.08f, 0.49f, 0.35f),
            rgbAccent = floatArrayOf(0.99f, 0.90f, 0.54f)
        ),
        TruckPaintLivery(
            id = "white_pearl",
            name = "Blanco Perla",
            primaryColor = Color(0xFFE5E9F0),
            accentColor = Color(0xFFDC2626),
            rgbPrimary = floatArrayOf(0.90f, 0.91f, 0.94f),
            rgbAccent = floatArrayOf(0.86f, 0.15f, 0.15f)
        )
    )

    val routes = listOf(
        MexicoRoute(
            id = "mx_57d",
            highwayCode = "CARR. 57D",
            originCity = "CDMX",
            destinationCity = "San Luis Potosí",
            routeTitle = "Corredor Industrial del Altiplano (1:1)",
            description = "Autopista real 1:1 pasando por pueblos, ranchos, gasolineras y casetas hacia Querétaro y SLP (425 km).",
            realWorldKm = 425,
            simulatedLengthMeters = 425_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 6,
            tollBoothCount = 6,
            basePayoutMxn = 48500,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.55f,
            startMapY = 0.68f,
            endMapX = 0.49f,
            endMapY = 0.52f
        ),
        MexicoRoute(
            id = "mx_40d",
            highwayCode = "CARR. 40D",
            originCity = "Durango",
            destinationCity = "Mazatlán",
            routeTitle = "El Espinazo del Diablo (1:1)",
            description = "Cruce real 1:1 de la Sierra Madre Occidental entre rancherías serranas y el Puente Baluarte (250 km).",
            realWorldKm = 250,
            simulatedLengthMeters = 250_000f,
            biome = MexicoBiome.SIERRA_MADRE,
            difficultyLabel = "Extrema",
            maxGradePercent = 11,
            tollBoothCount = 4,
            basePayoutMxn = 56400,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.38f,
            startMapY = 0.43f,
            endMapX = 0.31f,
            endMapY = 0.50f
        ),
        MexicoRoute(
            id = "mx_150d",
            highwayCode = "CARR. 150D",
            originCity = "Puebla",
            destinationCity = "Veracruz",
            routeTitle = "Cumbres de Maltrata (1:1)",
            description = "Descenso real 1:1 de 285 km cruzando pueblos de montaña, neblina y lluvia hacia el puerto del Golfo.",
            realWorldKm = 285,
            simulatedLengthMeters = 285_000f,
            biome = MexicoBiome.SELVA_NIEBLA,
            difficultyLabel = "Difícil",
            maxGradePercent = 10,
            tollBoothCount = 5,
            basePayoutMxn = 51800,
            defaultWeather = WeatherMode.MOUNTAIN_FOG,
            startMapX = 0.61f,
            startMapY = 0.71f,
            endMapX = 0.70f,
            endMapY = 0.70f
        ),
        MexicoRoute(
            id = "mx_15",
            highwayCode = "CARR. 15",
            originCity = "Hermosillo",
            destinationCity = "Nogales",
            routeTitle = "Desierto de Sonora (1:1)",
            description = "280 km reales en escala 1:1 entre ranchos ganaderos, sahuaros gigantes y pueblos del norte.",
            realWorldKm = 280,
            simulatedLengthMeters = 280_000f,
            biome = MexicoBiome.DESIERTO_SONORA,
            difficultyLabel = "Fácil",
            maxGradePercent = 4,
            tollBoothCount = 3,
            basePayoutMxn = 42200,
            defaultWeather = WeatherMode.CLEAR_SUNNY,
            startMapX = 0.21f,
            startMapY = 0.24f,
            endMapX = 0.20f,
            endMapY = 0.13f
        ),
        MexicoRoute(
            id = "mx_85d",
            highwayCode = "CARR. 85D",
            originCity = "Monterrey",
            destinationCity = "Nuevo Laredo",
            routeTitle = "Cañón de La Huasteca (1:1)",
            description = "225 km reales en escala 1:1 hacia la frontera norte con tráfico pesado y paradores mexicanos.",
            realWorldKm = 225,
            simulatedLengthMeters = 225_000f,
            biome = MexicoBiome.CANON_NORTE,
            difficultyLabel = "Media",
            maxGradePercent = 7,
            tollBoothCount = 3,
            basePayoutMxn = 44900,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.52f,
            startMapY = 0.36f,
            endMapX = 0.57f,
            endMapY = 0.27f
        )
    )

    fun truckById(id: TruckModelId): AmericanTruckSpec =
        trucks.firstOrNull { it.id == id } ?: trucks.first()

    fun liveryById(id: String): TruckPaintLivery =
        liveries.firstOrNull { it.id == id } ?: liveries.first()

    fun routeById(id: String): MexicoRoute =
        routes.firstOrNull { it.id == id } ?: routes.first()
}
