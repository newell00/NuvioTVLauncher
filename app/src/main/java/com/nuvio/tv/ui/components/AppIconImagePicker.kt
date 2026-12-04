@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One image on the TV. */
private data class TvImage(val uri: Uri, val name: String)

private const val MAX_IMAGES = 600

/** The TV's images (Android's media catalogue), newest first. */
private suspend fun loadTvImages(context: Context): List<TvImage> = withContext(Dispatchers.IO) {
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val columns = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
    val found = mutableListOf<TvImage>()
    runCatching {
        context.contentResolver.query(collection, columns, null, null, "${MediaStore.Images.Media.DATE_MODIFIED} DESC")?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val name = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            while (c.moveToNext() && found.size < MAX_IMAGES) {
                found += TvImage(ContentUris.withAppendedId(collection, c.getLong(id)), c.getString(name).orEmpty())
            }
        }
    }
    found
}

private val imagePermission: String
    get() = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

/**
 * Launcher: "Change icon" → an image on the TV, picked with the remote. Android's own file picker is built for touch and
 * shows no focus on a TV, so the TV's images are listed here in a grid with the launcher's focus ring. A file manager is
 * still offered for anything the grid doesn't list (or when access to images is refused).
 */
@Composable
internal fun AppIconImagePicker(onPick: (Uri) -> Unit, onBrowseFiles: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, imagePermission) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        asked = true
    }
    LaunchedEffect(Unit) { if (!granted) runCatching { askPermission.launch(imagePermission) }.onFailure { asked = true } }

    var images by remember { mutableStateOf<List<TvImage>?>(null) }
    LaunchedEffect(granted) { if (granted) images = loadTvImages(context) }

    val firstTile = remember { FocusRequester() }
    val browseButton = remember { FocusRequester() }

    Text(
        stringResource(R.string.app_menu_icon_images_title),
        style = MaterialTheme.typography.titleMedium,
        color = NuvioTheme.colors.TextSecondary,
        maxLines = 1
    )
    val loaded = images
    when {
        !granted -> Text(
            stringResource(if (asked) R.string.app_menu_icon_images_no_access else R.string.app_menu_icon_images_asking),
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        loaded == null -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
        loaded.isEmpty() -> Text(
            stringResource(R.string.app_menu_icon_images_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary
        )
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            modifier = Modifier.fillMaxWidth().height(320.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
        ) {
            itemsIndexed(loaded, key = { _, image -> image.uri.toString() }) { index, image ->
                ImageTile(
                    image = image,
                    onClick = { onPick(image.uri) },
                    modifier = if (index == 0) Modifier.focusRequester(firstTile) else Modifier
                )
            }
        }
    }
    // Focus starts on the first image, or on the file manager button when there are none.
    LaunchedEffect(granted, asked, loaded) {
        when {
            !loaded.isNullOrEmpty() -> runCatching { firstTile.requestFocus() }
            asked || loaded != null -> runCatching { browseButton.requestFocus() }
        }
    }
    Button(colors = appMenuButtonColors(), onClick = onBrowseFiles, modifier = Modifier.fillMaxWidth().focusRequester(browseButton)) {
        Text(stringResource(R.string.app_menu_icon_browse_files))
    }
    Button(colors = appMenuButtonColors(), onClick = onBack, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.app_menu_back))
    }
}

@Composable
private fun ImageTile(image: TvImage, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(116.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.06f),
            focusedContainerColor = NuvioTheme.colors.FocusBackground
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = appIconTileBorder()
    ) {
        Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            coil3.compose.AsyncImage(
                model = image.uri,
                contentDescription = image.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp))
            )
            Text(
                image.name,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** The launcher's focus ring for a tile in the Change icon dialog: images and icon pack icons. */
@Composable
internal fun appIconTileBorder() = ClickableSurfaceDefaults.border(
    focusedBorder = Border(BorderStroke(3.dp, NuvioTheme.colors.FocusRing), shape = RoundedCornerShape(10.dp))
)
