package com.example.data

import androidx.compose.ui.graphics.Color

enum class TruckOrigin(val label: String) {
    AMERICAN("EE. UU."),
    EUROPEAN("Europa")
}

enum class TruckModelId {
    KENVORT_W900L,
    KENVORT_T680_46,
    PETERBILD_389,
    FREIGHLINER_CASCADIA,
    INTERNACIONAL_LONESTAR,
    MACKO_ANTHEM,
    VOLVOX_VNL_860,
    WESTERNO_STAR_57X,
    SCANYO_S770,
    VOLVOX_FH16,
    MERCEDEZ_ACTROS,
    MANO_TGX,
    DAFO_XG_PLUS
}

data class EngineSoundProfile(
    val baseFreqMult: Float,
    val subWeight: Float,
    val gritWeight: Float,
    val secondHarm: Float,
    val injWeight: Float,
    val jakeMul: Float,
    val turboMul: Float,
    val isV8: Boolean = false,
    val mufflerCutoff: Float = 1.0f,
    val engineChar: Int = 0 // 0=Cummins ISX, 1=CAT C15, 2=Detroit DD15, 3=Volvo D13, 4=Scania V8, 5=MB OM471, 6=MAN D26, 7=Mack MP8
)

enum class HeadlightMode(val shortLabel: String, val label: String) {
    OFF("OFF", "Apagadas"),
    MARKERS("CUAR", "Cuartos"),
    LOW("BAJA", "Bajas"),
    HIGH("ALTA", "Altas")
}

enum class WiperMode(val shortLabel: String, val speedMult: Float) {
    OFF("OFF", 0f),
    LOW("LENT", 2.2f),
    HIGH("RÁP", 4.6f)
}

enum class CargoJobPhase {
    TO_LOAD,
    READY_TO_LOAD,
    IN_TRANSIT,
    READY_TO_UNLOAD,
    COMPLETED
}

enum class TrailerCouplingPhase {
    DETACHED_AT_ORIGIN,
    ALIGNED_FOR_COUPLING,
    HOSES_CONNECTED_GEAR_DOWN,
    COUPLED_IN_TRANSIT,
    PARKED_IN_DROP_BAY,
    GEAR_DOWN_NEEDS_UNCOUPLE,
    DELIVERED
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
    val hoodStyle: HoodStyle,
    val origin: TruckOrigin = TruckOrigin.AMERICAN,
    val soundProfile: EngineSoundProfile = EngineSoundProfile(1.0f, 0.62f, 0.14f, 0.28f, 0.10f, 1.0f, 0.55f, false)
)

enum class HoodStyle {
    CLASSIC_SQUARE,
    LONG_NOSE_389,
    AERO_SLOPED,
    AERO_T680_46,
    RETRO_LONESTAR,
    CHISELED_MACKO,
    AERO_VOLVOX_US,
    MUSCLE_WESTERNO,
    EURO_COE_SCANYO,
    EURO_COE_FH16,
    EURO_COE_ACTROS,
    EURO_COE_MANO,
    EURO_COE_DAFO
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
    FLATBED(
        title = "Plataforma Seca",
        cargoDescription = "Vigas de Acero y Bobinas",
        cargoMassKg = 27500f,
        payoutMultiplier = 1.32f
    ),
    FLATBED_MACHINERY(
        title = "Plana Maquinaria",
        cargoDescription = "Cargador y Retroexcavadora",
        cargoMassKg = 31500f,
        payoutMultiplier = 1.48f
    ),
    LOWBOY(
        title = "Cama Baja Pesada",
        cargoDescription = "Excavadora Industrial",
        cargoMassKg = 34500f,
        payoutMultiplier = 1.60f
    ),
    TANKER(
        title = "Pipa Cisterna",
        cargoDescription = "Combustible Diésel",
        cargoMassKg = 26500f,
        payoutMultiplier = 1.28f
    ),
    GRAIN_HOPPER(
        title = "Tolva Granera",
        cargoDescription = "Maíz y Sorgo del Bajío",
        cargoMassKg = 29000f,
        payoutMultiplier = 1.35f
    ),
    CAR_HAULER(
        title = "Madrina Autos",
        cargoDescription = "Camionetas y Sedanes Nuevos",
        cargoMassKg = 22500f,
        payoutMultiplier = 1.44f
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

enum class SettlementType {
    RANCHO,
    PUEBLO,
    CIUDAD
}

data class RouteSettlement(
    val name: String,
    val kmFromStart: Float,
    val type: SettlementType
)

data class RealGasStation(
    val name: String,
    val kmFromStart: Float
)

data class RealTollBooth(
    val name: String,
    val kmFromStart: Float,
    val feeMxn: Int = 245
)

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
    val endMapY: Float,
    val originCompany: String = "Central de Carga",
    val destinationCompany: String = "Centro Logístico",
    val settlements: List<RouteSettlement> = emptyList(),
    val realGasStations: List<RealGasStation> = emptyList(),
    val realTollBooths: List<RealTollBooth> = emptyList()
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
    LANDSCAPE("Horizontal")
}

enum class SteeringControlMode(val label: String, val description: String) {
    VIRTUAL_WHEEL("Volante Virtual", "Gira el volante táctil con retorno realista"),
    TOUCH_ARROWS("Flechas Táctiles", "Botones de precisión izquierda y derecha"),
    STEERING_SLIDER("Deslizador", "Barra horizontal de dirección directa")
}

enum class PedalControlMode(val label: String, val description: String) {
    SLIDING_PEDALS("Pedales Deslizantes", "Desliza verticalmente acelerador y freno de aire"),
    COMBINED_SLIDER("Pedal Único Deslizante", "Un solo deslizador: arriba acelera, abajo frena")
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
    val steeringReturnSpeed: Float = 1.0f,
    val pedalSensitivity: Float = 1.0f,
    val cameraLookSensitivity: Float = 1.0f,
    val exhaustSmokeEnabled: Boolean = true,
    val transmissionMode: TransmissionMode = TransmissionMode.AUTOMATIC,
    val hudLayout: CustomHudLayout = CustomHudLayout()
)

data class AudioSettings(
    val engineVolume: Float = 0.55f,
    val effectsVolume: Float = 0.58f,
    val musicVolume: Float = 0.65f,
    val muted: Boolean = false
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
            name = "Kenworth W900L",
            nickname = "El Patrón Clásico",
            description = "Cofre cuadrado clásico, escapes cromados gemelos y camarote AeroCab de 72\". Equilibrio puro en la Carr. 57.",
            horsePower = 625,
            torqueLbFt = 2100,
            gearCount = 18,
            sleeperLengthInches = 72,
            chassisMassKg = 9200f,
            fuelCapacityLiters = 1100f,
            maxSpeedKmh = 132f,
            hoodStyle = HoodStyle.CLASSIC_SQUARE,
            soundProfile = EngineSoundProfile(0.92f, 0.78f, 0.22f, 0.34f, 0.14f, 1.38f, 0.40f, false, 1.08f, 0) // Cummins ISX15 industrial bark
        ),
        AmericanTruckSpec(
            id = TruckModelId.PETERBILD_389,
            name = "Peterbilt 389",
            nickname = "Rey de la Velocidad",
            description = "Cofre extralargo de aluminio, faros clásicos en vainas cromadas y motor CAT C15 / V8 de máxima velocidad.",
            horsePower = 685,
            torqueLbFt = 2220,
            gearCount = 18,
            sleeperLengthInches = 78,
            chassisMassKg = 8950f,
            fuelCapacityLiters = 1050f,
            maxSpeedKmh = 142f,
            hoodStyle = HoodStyle.LONG_NOSE_389,
            soundProfile = EngineSoundProfile(0.84f, 0.88f, 0.24f, 0.40f, 0.10f, 1.44f, 0.48f, false, 0.96f, 1) // CAT C15 hollow deep growl
        ),
        AmericanTruckSpec(
            id = TruckModelId.FREIGHLINER_CASCADIA,
            name = "Freightliner Cascadia",
            nickname = "Sierra Eco-Aero",
            description = "Cabina alta Condo con faldones aerodinámicos y motor DD15; gran rendimiento de diésel y manejo ligero.",
            horsePower = 485,
            torqueLbFt = 1650,
            gearCount = 12,
            sleeperLengthInches = 72,
            chassisMassKg = 8200f,
            fuelCapacityLiters = 950f,
            maxSpeedKmh = 118f,
            hoodStyle = HoodStyle.AERO_SLOPED,
            soundProfile = EngineSoundProfile(1.04f, 0.56f, 0.09f, 0.20f, 0.08f, 0.78f, 0.58f, false, 0.76f, 2) // Detroit DD15 smooth turbine hum
        ),
        AmericanTruckSpec(
            id = TruckModelId.KENVORT_T680_46,
            name = "Kenworth T680-X #46",
            nickname = "Frontera #46",
            description = "Tractocamión aerodinámico de triple eje trasero en gris carbón #46, faldones con luces ámbar, rines negros mate, emblema MX/US/CA y deflector de techo alto.",
            horsePower = 565,
            torqueLbFt = 2050,
            gearCount = 18,
            sleeperLengthInches = 76,
            chassisMassKg = 9100f,
            fuelCapacityLiters = 1135f,
            maxSpeedKmh = 124f,
            hoodStyle = HoodStyle.AERO_T680_46,
            soundProfile = EngineSoundProfile(0.92f, 0.76f, 0.16f, 0.30f, 0.11f, 1.22f, 0.52f, false, 0.94f, 0) // Cummins X15 deep clean pull
        ),
        AmericanTruckSpec(
            id = TruckModelId.INTERNACIONAL_LONESTAR,
            name = "International LoneStar",
            nickname = "Águila del Norte",
            description = "Parrilla retro inclinada estilo Art-Deco, salpicaderas esculpidas y respuesta ágil para autopistas rápidas.",
            horsePower = 560,
            torqueLbFt = 1880,
            gearCount = 18,
            sleeperLengthInches = 73,
            chassisMassKg = 8850f,
            fuelCapacityLiters = 1020f,
            maxSpeedKmh = 126f,
            hoodStyle = HoodStyle.RETRO_LONESTAR,
            soundProfile = EngineSoundProfile(0.94f, 0.72f, 0.18f, 0.30f, 0.12f, 1.18f, 0.44f, false, 1.00f, 0) // Cummins X15
        ),
        AmericanTruckSpec(
            id = TruckModelId.MACKO_ANTHEM,
            name = "Mack Anthem",
            nickname = "Bestia de Carga",
            description = "Motor heavy-haul MP8 de torque brutal (730 HP) y defensa reforzada para subir la Sierra Madre con carga máxima.",
            horsePower = 730,
            torqueLbFt = 2500,
            gearCount = 16,
            sleeperLengthInches = 70,
            chassisMassKg = 9450f,
            fuelCapacityLiters = 1150f,
            maxSpeedKmh = 112f,
            hoodStyle = HoodStyle.CHISELED_MACKO,
            soundProfile = EngineSoundProfile(0.80f, 0.90f, 0.21f, 0.35f, 0.13f, 1.40f, 0.36f, false, 0.92f, 7) // Mack MP8 deep lugger
        ),
        AmericanTruckSpec(
            id = TruckModelId.VOLVOX_VNL_860,
            name = "Volvo VNL 860",
            nickname = "Confort Transcontinental",
            description = "Trompa inclinada ultra aerodinámica, cabina D13 silenciosa y gran eficiencia en rutas largas del Bajío y norte.",
            horsePower = 500,
            torqueLbFt = 1850,
            gearCount = 12,
            sleeperLengthInches = 77,
            chassisMassKg = 8450f,
            fuelCapacityLiters = 1135f,
            maxSpeedKmh = 124f,
            hoodStyle = HoodStyle.AERO_VOLVOX_US,
            soundProfile = EngineSoundProfile(1.06f, 0.48f, 0.08f, 0.18f, 0.07f, 0.68f, 0.50f, false, 0.68f, 3) // Volvo D13 refined quiet
        ),
        AmericanTruckSpec(
            id = TruckModelId.WESTERNO_STAR_57X,
            name = "Western Star 57X",
            nickname = "Trueno Cromado",
            description = "Tractocamión americano moderno de parrilla robusta, gran estabilidad lateral y respuesta deportiva en autopista.",
            horsePower = 605,
            torqueLbFt = 2050,
            gearCount = 18,
            sleeperLengthInches = 72,
            chassisMassKg = 8900f,
            fuelCapacityLiters = 1080f,
            maxSpeedKmh = 136f,
            hoodStyle = HoodStyle.MUSCLE_WESTERNO,
            soundProfile = EngineSoundProfile(0.95f, 0.72f, 0.16f, 0.30f, 0.10f, 1.12f, 0.52f, false, 0.88f, 2) // Detroit DD15/DD16 tuned
        ),
        AmericanTruckSpec(
            id = TruckModelId.SCANYO_S770,
            name = "Scania S770 V8",
            nickname = "Rey Europeo V8",
            description = "Cabina frontal europea (chato) con motor DC16 V8 de 770 HP, parrilla oscura escalonada y enorme visibilidad.",
            horsePower = 770,
            torqueLbFt = 2730,
            gearCount = 14,
            sleeperLengthInches = 62,
            chassisMassKg = 8600f,
            fuelCapacityLiters = 1200f,
            maxSpeedKmh = 138f,
            hoodStyle = HoodStyle.EURO_COE_SCANYO,
            origin = TruckOrigin.EUROPEAN,
            soundProfile = EngineSoundProfile(0.98f, 0.90f, 0.25f, 0.44f, 0.10f, 1.36f, 0.56f, true, 1.14f, 4) // Scania DC16 V8 rumble
        ),
        AmericanTruckSpec(
            id = TruckModelId.VOLVOX_FH16,
            name = "Volvo FH16 750",
            nickname = "Titan Nórdico",
            description = "Chato europeo sueco de cabina Globetrotter XL, faros LED en forma de martillo y fuerza descomunal en subidas.",
            horsePower = 750,
            torqueLbFt = 2620,
            gearCount = 14,
            sleeperLengthInches = 60,
            chassisMassKg = 8550f,
            fuelCapacityLiters = 1180f,
            maxSpeedKmh = 134f,
            hoodStyle = HoodStyle.EURO_COE_FH16,
            origin = TruckOrigin.EUROPEAN,
            soundProfile = EngineSoundProfile(1.00f, 0.66f, 0.11f, 0.22f, 0.08f, 0.90f, 0.56f, false, 0.78f, 3) // Volvo D16 smooth power
        ),
        AmericanTruckSpec(
            id = TruckModelId.MERCEDEZ_ACTROS,
            name = "Mercedes-Benz Actros L",
            nickname = "Elegancia Alemana",
            description = "Cabina europea GigaSpace de líneas limpias, motor OM471 y frenado electrónico suave.",
            horsePower = 625,
            torqueLbFt = 2210,
            gearCount = 12,
            sleeperLengthInches = 60,
            chassisMassKg = 8350f,
            fuelCapacityLiters = 1100f,
            maxSpeedKmh = 128f,
            hoodStyle = HoodStyle.EURO_COE_ACTROS,
            origin = TruckOrigin.EUROPEAN,
            soundProfile = EngineSoundProfile(1.08f, 0.54f, 0.09f, 0.21f, 0.08f, 0.74f, 0.54f, false, 0.72f, 5) // Mercedes OM471 Euro-refined
        ),
        AmericanTruckSpec(
            id = TruckModelId.MANO_TGX,
            name = "MAN TGX 18.640",
            nickname = "León de Carretera",
            description = "Cabina frontal alemana ágil con visera deportiva y gran equilibrio para carreteras federales estrechas como la 110.",
            horsePower = 640,
            torqueLbFt = 2210,
            gearCount = 14,
            sleeperLengthInches = 58,
            chassisMassKg = 8280f,
            fuelCapacityLiters = 1060f,
            maxSpeedKmh = 130f,
            hoodStyle = HoodStyle.EURO_COE_MANO,
            origin = TruckOrigin.EUROPEAN,
            soundProfile = EngineSoundProfile(0.99f, 0.62f, 0.14f, 0.27f, 0.11f, 0.96f, 0.46f, false, 0.84f, 6) // MAN D26/D38 crisp inline-6
        ),
        AmericanTruckSpec(
            id = TruckModelId.DAFO_XG_PLUS,
            name = "DAF XG+ 530",
            nickname = "Flecha Holandesa",
            description = "Cabina extendida de última generación con parabrisas panorámico, faldones integrales y consumo mínimo de diésel.",
            horsePower = 530,
            torqueLbFt = 1990,
            gearCount = 12,
            sleeperLengthInches = 64,
            chassisMassKg = 8150f,
            fuelCapacityLiters = 1160f,
            maxSpeedKmh = 126f,
            hoodStyle = HoodStyle.EURO_COE_DAFO,
            origin = TruckOrigin.EUROPEAN,
            soundProfile = EngineSoundProfile(1.05f, 0.58f, 0.11f, 0.22f, 0.09f, 0.86f, 0.45f, false, 0.78f, 3) // PACCAR MX-13 quiet efficiency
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
        ),
        TruckPaintLivery(
            id = "gunmetal_46",
            name = "Gris Carbón #46",
            primaryColor = Color(0xFF42464A),
            accentColor = Color(0xFF141619),
            rgbPrimary = floatArrayOf(0.26f, 0.275f, 0.295f),
            rgbAccent = floatArrayOf(0.08f, 0.09f, 0.11f)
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
            endMapY = 0.52f,
            settlements = listOf(
                RouteSettlement("CDMX Vallejo", 0f, SettlementType.CIUDAD),
                RouteSettlement("Tepotzotlán", 22f, SettlementType.PUEBLO),
                RouteSettlement("Tepeji del Río", 62f, SettlementType.PUEBLO),
                RouteSettlement("Rancho Palmillas", 122f, SettlementType.RANCHO),
                RouteSettlement("San Juan del Río", 158f, SettlementType.CIUDAD),
                RouteSettlement("Pedro Escobedo", 180f, SettlementType.PUEBLO),
                RouteSettlement("Querétaro", 210f, SettlementType.CIUDAD),
                RouteSettlement("Rancho Santa Rosa", 242f, SettlementType.RANCHO),
                RouteSettlement("San José Iturbide", 275f, SettlementType.PUEBLO),
                RouteSettlement("San Luis de la Paz", 320f, SettlementType.PUEBLO),
                RouteSettlement("Santa María del Río", 375f, SettlementType.PUEBLO),
                RouteSettlement("San Luis Potosí", 425f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Parador Tepotzotlán", 0.55f),
                RealGasStation("Servicio Tepeji", 60f),
                RealGasStation("Parador Palmillas", 148f),
                RealGasStation("Estación Querétaro Norte", 216f),
                RealGasStation("Parador Santa María", 370f)
            ),
            realTollBooths = listOf(
                RealTollBooth("Caseta Tepotzotlán", 23f, 198),
                RealTollBooth("Caseta Jorobas", 46f, 165),
                RealTollBooth("Caseta Palmillas", 143f, 245),
                RealTollBooth("Caseta Chichimequillas", 220f, 210),
                RealTollBooth("Caseta San Luis de la Paz", 322f, 185),
                RealTollBooth("Caseta Santa María", 380f, 215)
            )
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
            endMapY = 0.50f,
            realTollBooths = listOf(
                RealTollBooth("Caseta Llano Grande", 62f, 210),
                RealTollBooth("Caseta Coscomate", 118f, 340),
                RealTollBooth("Caseta Mesillas", 185f, 265),
                RealTollBooth("Caseta Mazatlán", 232f, 190)
            )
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
            endMapY = 0.70f,
            realTollBooths = listOf(
                RealTollBooth("Caseta Amozoc", 18f, 145),
                RealTollBooth("Caseta Esperanza", 95f, 235),
                RealTollBooth("Caseta Fortín", 158f, 160),
                RealTollBooth("Caseta Cuitláhuac", 205f, 195),
                RealTollBooth("Caseta Paso del Toro", 268f, 150)
            )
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
        ),
        MexicoRoute(
            id = "mx_110_salamanca",
            highwayCode = "CARR. 110",
            originCity = "La Piedad",
            destinationCity = "Salamanca",
            routeTitle = "Carretera 110 a Salamanca",
            description = "Tramo federal real pasando por Abasolo, campos agrícolas del Bajío y la zona petrolera hacia Salamanca (92 km).",
            realWorldKm = 92,
            simulatedLengthMeters = 92_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Fácil",
            maxGradePercent = 4,
            tollBoothCount = 2,
            basePayoutMxn = 24800,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.43f,
            startMapY = 0.65f,
            endMapX = 0.48f,
            endMapY = 0.61f,
            settlements = listOf(
                RouteSettlement("La Piedad", 0f, SettlementType.CIUDAD),
                RouteSettlement("Santa Ana Pacueco", 8f, SettlementType.PUEBLO),
                RouteSettlement("Rancho La Estancia", 18f, SettlementType.RANCHO),
                RouteSettlement("Pénjamo", 28f, SettlementType.CIUDAD),
                RouteSettlement("Cuerámaro Entronque", 38f, SettlementType.PUEBLO),
                RouteSettlement("Abasolo", 53f, SettlementType.PUEBLO),
                RouteSettlement("Rancho Santa Elena", 62f, SettlementType.RANCHO),
                RouteSettlement("Pueblo Nuevo", 72f, SettlementType.PUEBLO),
                RouteSettlement("Rancho El Divisador", 82f, SettlementType.RANCHO),
                RouteSettlement("Salamanca", 92f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Estación Santa Ana Pacueco", 0.42f),
                RealGasStation("Servicio Federal Pénjamo", 29f),
                RealGasStation("Parador El Bajío Abasolo", 54f),
                RealGasStation("Estación Pueblo Nuevo", 73f),
                RealGasStation("Servicio Salamanca Sur", 88f)
            )
        ),
        MexicoRoute(
            id = "mx_110_irapuato",
            highwayCode = "CARR. 110 / 45",
            originCity = "Irapuato",
            destinationCity = "Salamanca",
            routeTitle = "Corredor Corto a Salamanca",
            description = "Viaje regional rápido por el corazón de Guanajuato ideal para probar camiones nuevos y recargas de diésel (28 km).",
            realWorldKm = 28,
            simulatedLengthMeters = 28_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Rápida",
            maxGradePercent = 3,
            tollBoothCount = 1,
            basePayoutMxn = 13500,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.46f,
            startMapY = 0.61f,
            endMapX = 0.49f,
            endMapY = 0.62f,
            settlements = listOf(
                RouteSettlement("Irapuato", 0f, SettlementType.CIUDAD),
                RouteSettlement("Rancho San José", 9f, SettlementType.RANCHO),
                RouteSettlement("Valtierrilla", 17f, SettlementType.PUEBLO),
                RouteSettlement("Salamanca", 28f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Servicio Irapuato Sur", 0.42f),
                RealGasStation("Parador Carr. 45", 13f),
                RealGasStation("Estación Salamanca Poniente", 24f)
            )
        ),
        MexicoRoute(
            id = "mx_45d_bajio",
            highwayCode = "CARR. 45D",
            originCity = "Celaya",
            destinationCity = "León",
            routeTitle = "Autopista Industrial del Bajío",
            description = "Corredor logístico entre Celaya, Salamanca, Irapuato, Silao y León con abundante tráfico comercial (125 km).",
            realWorldKm = 125,
            simulatedLengthMeters = 125_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 5,
            tollBoothCount = 3,
            basePayoutMxn = 31200,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.50f,
            startMapY = 0.62f,
            endMapX = 0.43f,
            endMapY = 0.57f
        ),
        MexicoRoute(
            id = "mx_57_matehuala",
            highwayCode = "CARR. 57",
            originCity = "San Luis Potosí",
            destinationCity = "Matehuala",
            routeTitle = "Rectas del Altiplano Potosino",
            description = "Tramo semidesértico veloz de 192 km con vientos cruzados, paradores diesel y largos rebases en carretera federal.",
            realWorldKm = 192,
            simulatedLengthMeters = 192_000f,
            biome = MexicoBiome.DESIERTO_SONORA,
            difficultyLabel = "Media",
            maxGradePercent = 5,
            tollBoothCount = 2,
            basePayoutMxn = 37400,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.49f,
            startMapY = 0.52f,
            endMapX = 0.51f,
            endMapY = 0.42f
        ),
        MexicoRoute(
            id = "mx_15d_gdl_tepic",
            highwayCode = "CARR. 15D",
            originCity = "Guadalajara",
            destinationCity = "Tepic",
            routeTitle = "Plan de Barrancas",
            description = "Curvas intensas, túneles y puentes monumentales desde Tequila hasta la sierra de Nayarit (215 km).",
            realWorldKm = 215,
            simulatedLengthMeters = 215_000f,
            biome = MexicoBiome.SIERRA_MADRE,
            difficultyLabel = "Difícil",
            maxGradePercent = 9,
            tollBoothCount = 4,
            basePayoutMxn = 46800,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.37f,
            startMapY = 0.62f,
            endMapX = 0.32f,
            endMapY = 0.56f,
            originCompany = "CEDIS Zapopan",
            destinationCompany = "Terminal Nayarit"
        ),
        // Outgoing hub routes from SALAMANCA (default player home base!)
        MexicoRoute(
            id = "mx_sal_110_piedad",
            highwayCode = "CARR. 110",
            originCity = "Salamanca",
            destinationCity = "La Piedad",
            routeTitle = "Salamanca → La Piedad por la 110",
            description = "Sal desde la terminal industrial de Salamanca rumbo a Abasolo y La Piedad por la carretera federal 110.",
            realWorldKm = 92,
            simulatedLengthMeters = 92_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Fácil",
            maxGradePercent = 4,
            tollBoothCount = 2,
            basePayoutMxn = 25200,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.48f,
            startMapY = 0.61f,
            endMapX = 0.43f,
            endMapY = 0.65f,
            originCompany = "Refinería El Bajío",
            destinationCompany = "Agroindustrial La Piedad",
            settlements = listOf(
                RouteSettlement("Salamanca", 0f, SettlementType.CIUDAD),
                RouteSettlement("Rancho El Divisador", 9f, SettlementType.RANCHO),
                RouteSettlement("Pueblo Nuevo", 20f, SettlementType.PUEBLO),
                RouteSettlement("Rancho Santa Elena", 30f, SettlementType.RANCHO),
                RouteSettlement("Abasolo", 39f, SettlementType.PUEBLO),
                RouteSettlement("Huanímaro Entronque", 48f, SettlementType.RANCHO),
                RouteSettlement("Cuerámaro Entronque", 55f, SettlementType.PUEBLO),
                RouteSettlement("Pénjamo", 64f, SettlementType.CIUDAD),
                RouteSettlement("Rancho La Estancia", 74f, SettlementType.RANCHO),
                RouteSettlement("Santa Ana Pacueco", 84f, SettlementType.PUEBLO),
                RouteSettlement("La Piedad", 92f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Estación Salamanca Sur", 0.42f),
                RealGasStation("Estación Pueblo Nuevo", 19f),
                RealGasStation("Parador El Bajío Abasolo", 38f),
                RealGasStation("Servicio Federal Pénjamo", 62f),
                RealGasStation("Estación Santa Ana Pacueco", 83f)
            )
        ),
        MexicoRoute(
            id = "mx_sal_irapuato",
            highwayCode = "CARR. 45",
            originCity = "Salamanca",
            destinationCity = "Irapuato",
            routeTitle = "Enlace Industrial Salamanca–Irapuato",
            description = "Ruta corta de carga industrial y alimentos entre la planta de Salamanca y el CEDIS de Irapuato.",
            realWorldKm = 28,
            simulatedLengthMeters = 28_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Rápida",
            maxGradePercent = 3,
            tollBoothCount = 1,
            basePayoutMxn = 14200,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.48f,
            startMapY = 0.61f,
            endMapX = 0.46f,
            endMapY = 0.61f,
            originCompany = "Refinería El Bajío",
            destinationCompany = "CEDIS Irapuato",
            settlements = listOf(
                RouteSettlement("Salamanca", 0f, SettlementType.CIUDAD),
                RouteSettlement("Rancho La Palma", 6f, SettlementType.RANCHO),
                RouteSettlement("Valtierrilla", 11f, SettlementType.PUEBLO),
                RouteSettlement("Rancho San José", 18f, SettlementType.RANCHO),
                RouteSettlement("Irapuato", 28f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Estación Salamanca Poniente", 0.42f),
                RealGasStation("Parador Carr. 45", 12f),
                RealGasStation("Servicio Irapuato Sur", 24f)
            )
        ),
        MexicoRoute(
            id = "mx_sal_leon",
            highwayCode = "CARR. 45D",
            originCity = "Salamanca",
            destinationCity = "León",
            routeTitle = "Autopista del Bajío a León",
            description = "Carga directa por Irapuato y Silao hasta el Parque Industrial de León.",
            realWorldKm = 98,
            simulatedLengthMeters = 98_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 5,
            tollBoothCount = 2,
            basePayoutMxn = 28900,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.48f,
            startMapY = 0.61f,
            endMapX = 0.43f,
            endMapY = 0.57f,
            originCompany = "Logística Salamanca",
            destinationCompany = "Parque Industrial León",
            settlements = listOf(
                RouteSettlement("Salamanca", 0f, SettlementType.CIUDAD),
                RouteSettlement("Valtierrilla", 9f, SettlementType.PUEBLO),
                RouteSettlement("Irapuato", 26f, SettlementType.CIUDAD),
                RouteSettlement("Rancho El Copal", 40f, SettlementType.RANCHO),
                RouteSettlement("Silao", 58f, SettlementType.PUEBLO),
                RouteSettlement("Puerto Interior", 69f, SettlementType.CIUDAD),
                RouteSettlement("Rancho Duarte", 82f, SettlementType.RANCHO),
                RouteSettlement("León", 98f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Estación Salamanca Norte", 0.42f),
                RealGasStation("Parador Libramiento Irapuato", 27f),
                RealGasStation("Servicio Silao Federal", 57f),
                RealGasStation("Parador Puerto Interior", 70f),
                RealGasStation("Estación León Sur", 93f)
            )
        ),
        MexicoRoute(
            id = "mx_sal_qro",
            highwayCode = "CARR. 45D",
            originCity = "Salamanca",
            destinationCity = "Querétaro",
            routeTitle = "Corredor Automotriz a Querétaro",
            description = "Autopista pesada pasando por Celaya hacia la planta logística de Querétaro.",
            realWorldKm = 112,
            simulatedLengthMeters = 112_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 6,
            tollBoothCount = 3,
            basePayoutMxn = 31500,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.48f,
            startMapY = 0.61f,
            endMapX = 0.53f,
            endMapY = 0.63f,
            originCompany = "Armadora El Bajío",
            destinationCompany = "Planta Querétaro Norte",
            settlements = listOf(
                RouteSettlement("Salamanca", 0f, SettlementType.CIUDAD),
                RouteSettlement("Villagrán", 20f, SettlementType.PUEBLO),
                RouteSettlement("Cortazar", 28f, SettlementType.PUEBLO),
                RouteSettlement("Celaya", 42f, SettlementType.CIUDAD),
                RouteSettlement("Apaseo el Grande", 60f, SettlementType.PUEBLO),
                RouteSettlement("Apaseo el Alto", 76f, SettlementType.PUEBLO),
                RouteSettlement("Rancho El Castillo", 92f, SettlementType.RANCHO),
                RouteSettlement("Querétaro", 112f, SettlementType.CIUDAD)
            ),
            realGasStations = listOf(
                RealGasStation("Salida Salamanca Oriente", 0.55f),
                RealGasStation("Parador Cortazar", 27f),
                RealGasStation("Servicio Libramiento Celaya", 43f),
                RealGasStation("Estación Apaseo", 63f),
                RealGasStation("Parador Querétaro Poniente", 104f)
            ),
            realTollBooths = listOf(
                RealTollBooth("Caseta Salamanca", 12f, 195),
                RealTollBooth("Caseta Celaya", 45f, 235),
                RealTollBooth("Caseta Querétaro", 98f, 255)
            )
        ),
        MexicoRoute(
            id = "mx_qro_cdmx",
            highwayCode = "CARR. 57D",
            originCity = "Querétaro",
            destinationCity = "CDMX",
            routeTitle = "Bajada a la Ciudad de México",
            description = "Autopista 57D cruzando San Juan del Río y caseta Tepotzotlán rumbo a Vallejo.",
            realWorldKm = 210,
            simulatedLengthMeters = 210_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 6,
            tollBoothCount = 4,
            basePayoutMxn = 39800,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.53f,
            startMapY = 0.63f,
            endMapX = 0.55f,
            endMapY = 0.68f,
            originCompany = "Planta Querétaro Norte",
            destinationCompany = "CEDIS Vallejo CDMX"
        ),
        MexicoRoute(
            id = "mx_leon_gdl",
            highwayCode = "CARR. 45D / 80D",
            originCity = "León",
            destinationCity = "Guadalajara",
            routeTitle = "León → Guadalajara Altos",
            description = "Autopista de cuota por Lagos de Moreno y Zapotlanejo hacia la zona industrial tapatía.",
            realWorldKm = 218,
            simulatedLengthMeters = 218_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 6,
            tollBoothCount = 4,
            basePayoutMxn = 41500,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.43f,
            startMapY = 0.57f,
            endMapX = 0.37f,
            endMapY = 0.62f,
            originCompany = "Parque Industrial León",
            destinationCompany = "CEDIS Zapopan"
        ),
        MexicoRoute(
            id = "mx_piedad_gdl",
            highwayCode = "CARR. 110 / 90",
            originCity = "La Piedad",
            destinationCity = "Guadalajara",
            routeTitle = "La Piedad → Guadalajara",
            description = "Ruta comercial entre Michoacán y Jalisco pasando por La Barca y Ocotlán.",
            realWorldKm = 168,
            simulatedLengthMeters = 168_000f,
            biome = MexicoBiome.ALTIPLANO,
            difficultyLabel = "Media",
            maxGradePercent = 5,
            tollBoothCount = 2,
            basePayoutMxn = 33400,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.43f,
            startMapY = 0.65f,
            endMapX = 0.37f,
            endMapY = 0.62f,
            originCompany = "Agroindustrial La Piedad",
            destinationCompany = "CEDIS Zapopan"
        ),
        MexicoRoute(
            id = "mx_cdmx_puebla",
            highwayCode = "CARR. 150D",
            originCity = "CDMX",
            destinationCity = "Puebla",
            routeTitle = "Cruce Río Frío a Puebla",
            description = "Subida empinada de montaña por Río Frío con bajada a la zona automotriz de Puebla.",
            realWorldKm = 132,
            simulatedLengthMeters = 132_000f,
            biome = MexicoBiome.SIERRA_MADRE,
            difficultyLabel = "Media",
            maxGradePercent = 8,
            tollBoothCount = 2,
            basePayoutMxn = 29600,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.55f,
            startMapY = 0.68f,
            endMapX = 0.61f,
            endMapY = 0.71f,
            originCompany = "CEDIS Vallejo CDMX",
            destinationCompany = "Armadora Puebla"
        ),
        MexicoRoute(
            id = "mx_slp_mty",
            highwayCode = "CARR. 57",
            originCity = "San Luis Potosí",
            destinationCity = "Monterrey",
            routeTitle = "SLP → Monterrey por Saltillo",
            description = "Largo corredor industrial del norte hacia la zona acerera de Monterrey.",
            realWorldKm = 520,
            simulatedLengthMeters = 520_000f,
            biome = MexicoBiome.CANON_NORTE,
            difficultyLabel = "Difícil",
            maxGradePercent = 7,
            tollBoothCount = 5,
            basePayoutMxn = 64800,
            defaultWeather = WeatherMode.AUTO_DYNAMIC,
            startMapX = 0.49f,
            startMapY = 0.52f,
            endMapX = 0.52f,
            endMapY = 0.36f,
            originCompany = "Parque Industrial SLP",
            destinationCompany = "Acerera del Norte"
        )
    )

    val availableCities: List<String> by lazy {
        routes.map { it.originCity }.distinct().sorted()
    }

    fun routesFromCity(city: String): List<MexicoRoute> {
        val exact = routes.filter { it.originCity.equals(city, ignoreCase = true) }
        return if (exact.isNotEmpty()) exact else routes
    }

    fun truckById(id: TruckModelId): AmericanTruckSpec =
        trucks.firstOrNull { it.id == id } ?: trucks.first()

    fun liveryById(id: String): TruckPaintLivery =
        liveries.firstOrNull { it.id == id } ?: liveries.first()

    fun routeById(id: String): MexicoRoute =
        routes.firstOrNull { it.id == id } ?: routes.first()
}
