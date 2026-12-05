package com.efenlbnt.fitnesslog.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.centeredContentWidth
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

/** Open source licenses of the app's dependencies, read from the list generated at build time (AboutLibraries). */
@Composable
fun LicensesScreen(onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    val libraries by produceLibraries(R.raw.aboutlibraries)
    LicensesScreen(libraries = libraries, onBackClick = onBackClick, modifier = modifier)
}

/** @param libraries `null` while the list is being read. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(libraries: Libs?, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_licenses_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.licenses_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (libraries == null) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            LibrariesContainer(
                libraries = libraries,
                modifier = Modifier
                    .fillMaxSize()
                    .centeredContentWidth(),
                contentPadding = innerPadding,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun LicensesScreenLoadingPreview() {
    FitnessLogTheme(dynamicColor = false) {
        LicensesScreen(libraries = null, onBackClick = {})
    }
}
