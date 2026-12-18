package com.talkglove.tg1

/**
 * Single source of truth for the TG1 wire format. Firmware, this parser and the unit tests must agree
 * on everything here:
 *
 * `TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps`
 *
 * One CR+LF-terminated ASCII line every 50 ms (20 Hz) at 38,400 baud 8N1 over HC-05 SPP.
 */
object Tg1Protocol {
    const val HEADER = "TG1"
    const val FIELD_COUNT = 14
    val FIELD_NAMES: List<String> = listOf(
        "TG1", "sequence", "uptime_ms",
        "thumb_adc", "index_adc", "middle_adc", "ring_adc", "little_adc",
        "ax_mg", "ay_mg", "az_mg", "gx_mdps", "gy_mdps", "gz_mdps",
    )

    const val BAUD = 38_400
    const val PERIOD_MS = 50L
    const val RATE_HZ = 20

    /** Hard per-frame budget at 38,400 baud and 20 Hz (38,400 / 10 bits / 20). */
    const val FRAME_BUDGET_BYTES = 192
    /** Firmware worst case is about 95-100 bytes; anything longer than the budget is garbage. */
    const val MAX_LINE_BYTES = FRAME_BUDGET_BYTES

    /** 10-bit ADC. */
    const val ADC_MAX = 1023
    /** uint32 sequence and millis() on the ATmega328P. */
    const val UINT32_MAX = 0xFFFF_FFFFL

    /** MPU6050 at +-4 g: raw * 125 / 1024 -> |mg| <= 4000. */
    const val ACCEL_LIMIT_MG = 4_000
    /** MPU6050 at +-500 dps: raw * 2000 / 131 -> |mdps| <= 500,274. */
    const val GYRO_LIMIT_MDPS = 500_274
}

/**
 * Flex-sensor envelope on the 5 V ratiometric rail (dividers share the AVCC net).
 * counts = V / 5 x 1023. Bending a finger LOWERS the count.
 */
object FlexEnvelope {
    const val VCC_NOMINAL = 5.0
    /** Nominal flat: 1.429 V. */
    const val FLAT_NOMINAL_COUNTS = 293
    /** Full tolerance envelope: 0.353-1.875 V. */
    const val MIN_COUNTS = 72
    const val MAX_COUNTS = 384

    fun contains(counts: Int): Boolean = counts in MIN_COUNTS..MAX_COUNTS

    /** counts -> volts. Pass the measured rail voltage once it is known; 5 V is only nominal. */
    fun toVolts(counts: Int, vcc: Double = VCC_NOMINAL): Double = counts * vcc / Tg1Protocol.ADC_MAX
}
