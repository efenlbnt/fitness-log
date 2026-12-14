package com.efenlbnt.fitnesslog.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavBackStackEntry

/*
 * Material motion for the navigation graph:
 * - Fade through between screens without a spatial relation (the bottom bar tabs): the old screen fades out quickly,
 *   then the new one fades in.
 * - Detail and editor screens slide in a little from the end side while fading in, and slide back out when closed.
 */

private const val FADE_OUT_MILLIS = 90
private const val FADE_IN_MILLIS = 210
private const val DETAIL_ENTER_MILLIS = 300
private const val DETAIL_EXIT_MILLIS = 200

/** Fraction of the container width a detail screen slides over; a full-width slide is too heavy for this app. */
private const val DETAIL_SLIDE_DIVISOR = 5

internal fun fadeThroughEnter(): EnterTransition =
    fadeIn(tween(durationMillis = FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS, easing = LinearOutSlowInEasing))

internal fun fadeThroughExit(): ExitTransition = fadeOut(tween(durationMillis = FADE_OUT_MILLIS))

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.detailEnter(): EnterTransition =
    slideIntoContainer(
        towards = SlideDirection.Start,
        animationSpec = tween(durationMillis = DETAIL_ENTER_MILLIS, easing = LinearOutSlowInEasing),
        initialOffset = { it / DETAIL_SLIDE_DIVISOR },
    ) + fadeIn(tween(durationMillis = DETAIL_ENTER_MILLIS, easing = LinearOutSlowInEasing))

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.detailPopExit(): ExitTransition =
    slideOutOfContainer(
        towards = SlideDirection.End,
        animationSpec = tween(durationMillis = DETAIL_EXIT_MILLIS, easing = FastOutLinearInEasing),
        targetOffset = { it / DETAIL_SLIDE_DIVISOR },
    ) + fadeOut(tween(durationMillis = DETAIL_EXIT_MILLIS, easing = FastOutLinearInEasing))
