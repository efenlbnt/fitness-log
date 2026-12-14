package com.efenlbnt.fitnesslog.domain.model

/** Whether Health Connect can be used on this device. */
enum class HealthConnectAvailability {
    AVAILABLE,

    /** Supported, but the Health Connect app is missing or must be updated (both fixed from the Play Store). */
    NOT_INSTALLED,

    /** The device cannot run Health Connect; the feature is hidden. */
    NOT_SUPPORTED,
}
