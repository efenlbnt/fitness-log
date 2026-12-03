package com.efenlbnt.fitnesslog.ui.exercises

import java.util.Locale

/**
 * Normalizes text for search and duplicate-name checks: trims, folds case and treats the Turkish
 * `İ`/`ı` and the Latin `I`/`i` as the same letter, so e.g. "incline" matches "İncline" and "ıs" matches "Is"
 * regardless of the device language.
 */
internal fun String.normalizeForSearch(): String = trim()
    .replace('İ', 'i')
    .replace('I', 'i')
    .replace('ı', 'i')
    .lowercase(Locale.ROOT)
