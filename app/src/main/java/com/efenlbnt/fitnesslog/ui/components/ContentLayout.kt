package com.efenlbnt.fitnesslog.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Widest the content of a screen gets, padding included; wider windows (tablets, landscape) center it. */
internal val ContentMaxWidth = 720.dp

/**
 * Fills the available width up to [ContentMaxWidth] and centers the content when the window is wider; for content
 * that is not a single list (see [CenteredLazyColumn] for that). Apply after the size modifiers of the screen's
 * content area, e.g. after `fillMaxSize()`.
 */
internal fun Modifier.centeredContentWidth(): Modifier = wrapContentWidth(Alignment.CenterHorizontally)
    .widthIn(max = ContentMaxWidth)
    .fillMaxWidth()

/**
 * A [LazyColumn] filling [modifier]'s bounds whose items are at most [ContentMaxWidth] wide (with [contentPadding])
 * and centered. The extra width is added to the side padding, so the whole width still scrolls the list.
 */
@Composable
internal fun CenteredLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyListScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val layoutDirection = LocalLayoutDirection.current
        val extra = ((maxWidth - ContentMaxWidth) / 2).coerceAtLeast(0.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection) + extra,
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(layoutDirection) + extra,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

/**
 * Fills [modifier]'s bounds and centers [content] in them; scrolls vertically when it does not fit, e.g. an empty
 * state on a landscape phone.
 */
@Composable
internal fun ScrollableCenteredBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** Light and dark previews on a landscape tablet and a landscape phone, to check the layout of wide windows. */
@Preview(name = "Tablet", device = WIDE_TABLET)
@Preview(name = "Tablet dark", device = WIDE_TABLET, uiMode = UI_MODE_DARK)
@Preview(name = "Landscape phone", device = LANDSCAPE_PHONE)
@Preview(name = "Landscape phone dark", device = LANDSCAPE_PHONE, uiMode = UI_MODE_DARK)
internal annotation class PreviewWideLightDark

private const val WIDE_TABLET = "spec:width=1280dp,height=800dp,dpi=240"
private const val LANDSCAPE_PHONE = "spec:width=891dp,height=411dp,dpi=420"
private const val UI_MODE_DARK = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL
