package com.eduvf.ubicar.ui.details.components

import androidx.compose.foundation.layout.height
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eduvf.ubicar.R

enum class MediaType { PHOTOS, VIDEOS, AUDIOS }

@Composable
fun MediaTabs(
    selectedTab: MediaType,
    onTabSelected: (MediaType) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = MediaType.entries.toTypedArray()
    TabRow(
        selectedTabIndex = tabs.indexOf(selectedTab),
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        indicator = { tabPositions ->
            if (tabPositions.isNotEmpty() && tabs.indexOf(selectedTab) < tabPositions.size) {
                TabRowDefaults.SecondaryIndicator(
                    Modifier.tabIndicatorOffset(tabPositions[tabs.indexOf(selectedTab)])
                )
            }
        },
        divider = {}
    ) {
        tabs.forEach { tab ->
            Tab(
                selected = tab == selectedTab,
                onClick = { onTabSelected(tab) },
                text = {
                    Text(text = when(tab) {
                        MediaType.PHOTOS -> stringResource(id = R.string.media_tab_photos)
                        MediaType.VIDEOS -> stringResource(id = R.string.media_tab_videos)
                        MediaType.AUDIOS -> stringResource(id = R.string.media_tab_audios)
                    })
                },
                modifier = Modifier.height(48.dp)
            )
        }
    }
}