package com.efenlbnt.fitnesslog.ui.components

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The app language for ViewModels: exercise names, their order, the first day of the week and the decimal separator
 * of weight fields. ViewModels outlive the activity, which is recreated when the in-app language changes, so they
 * combine [locale] instead of reading the language once. Composables read [currentLocale] instead.
 *
 * Updated from the configuration of each created [AppCompatActivity]: below Android 13 AppCompat applies the in-app
 * language only to its activities, not to the application's resources or other activities. The first value is
 * [Locale.getDefault], which AppCompat (and the platform from Android 13 on) sets to the app language before the
 * first activity is created.
 */
@Singleton
class AppLocale @Inject constructor(@ApplicationContext context: Context) {

    private val current = MutableStateFlow(Locale.getDefault())

    val locale: StateFlow<Locale> = current.asStateFlow()

    init {
        (context as Application).registerActivityLifecycleCallbacks(
            object : ActivityCreatedCallback() {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    if (activity is AppCompatActivity) current.value = activity.resources.configuration.locales[0]
                }
            },
        )
    }

    /** Only [onActivityCreated] is of interest. */
    private abstract class ActivityCreatedCallback : Application.ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) = Unit

        override fun onActivityResumed(activity: Activity) = Unit

        override fun onActivityPaused(activity: Activity) = Unit

        override fun onActivityStopped(activity: Activity) = Unit

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
