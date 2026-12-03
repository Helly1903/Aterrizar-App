package com.example.aterrizar_app.data.remote.weather

data class CoordenadasDestino(
    val latitud: Double,
    val longitud: Double,
    val localidadReferencia: String
)

val coordenadasPorDestino = mapOf(
    1 to CoordenadasDestino(10.3910, -75.4794, "Cartagena"),
    2 to CoordenadasDestino(21.1619, -86.8515, "Cancún"),
    3 to CoordenadasDestino(-13.1548, -72.5259, "Aguas Calientes"),
    4 to CoordenadasDestino(41.9028, 12.4964, "Roma"),
    5 to CoordenadasDestino(48.8566, 2.3522, "París"),
    6 to CoordenadasDestino(36.3932, 25.4615, "Santorini"),
    7 to CoordenadasDestino(-22.9068, -43.1729, "Río de Janeiro"),
    8 to CoordenadasDestino(-50.3376, -72.2648, "El Calafate")
)
