package com.indidevs.virtumic.ui.component

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.indidevs.virtumic.R
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.util.withJson

@Composable
fun AboutDialog(onDismiss: () -> Unit, bottomInset: Dp = 0.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val libraries = remember(context) {
        Libs.Builder().withJson(context, R.raw.aboutlibraries).build()
    }

    val appName = stringResource(id = R.string.app_name)

    val author = remember(context) {
        runCatching {
            context.packageManager.getApplicationInfo(context.packageName, 0)
                .metaData?.getString("com.indidevs.app.AUTHOR")
        }.getOrNull() ?: "IndiDevs"
    }

    val license = remember(context) {
        runCatching {
            context.packageManager.getApplicationInfo(context.packageName, 0)
                .metaData?.getString("com.indidevs.app.LICENSE")
        }.getOrNull() ?: "MIT"
    }

    val versionName = remember(context) {
        val inferred = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
        when (inferred) {
            null -> "could not infer"
            "0.0.0" -> "[DEBUG]"
            else -> inferred
        }
    }

    var showLibrariesList by remember { mutableStateOf(false) }
    val expandedLibraries = remember { mutableStateMapOf<String, Boolean>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    onDismiss()
                }
                .padding(top = 64.dp, bottom = 48.dp + bottomInset, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val availableHeight = maxHeight
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .then(
                        if (showLibrariesList) {
                            Modifier.height(availableHeight)
                        } else {
                            Modifier.wrapContentHeight()
                        }
                    )
                    .clickable(enabled = false) {},
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .then(
                                if (showLibrariesList) {
                                    Modifier.height(availableHeight)
                                } else {
                                    Modifier.wrapContentHeight()
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(colorResource(id = R.color.ic_launcher_background)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = R.drawable.ic_launcher_foreground
                                    ),
                                    contentDescription = "App Logo",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .graphicsLayer(scaleX = 1.5f, scaleY = 1.5f)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = appName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "By $author",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Version $versionName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.app_tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "License: $license",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            LabeledLink(
                                label = "Source",
                                url = stringResource(id = R.string.project_source_url),
                                onLinkClick = { openUrl(context, it) },
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            LabeledLink(
                                label = "Mirror",
                                url = stringResource(id = R.string.project_mirror_url),
                                onLinkClick = { openUrl(context, it) },
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        DisableSelection {
                            OutlinedButton(
                                onClick = { showLibrariesList = !showLibrariesList },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Code library dependencies")
                                    Icon(
                                        imageVector = if (showLibrariesList) {
                                            Icons.Default.ArrowDropUp
                                        } else {
                                            Icons.Default.ArrowDropDown
                                        },
                                        contentDescription = null
                                    )
                                }
                            }
                        }

                        if (showLibrariesList) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val listState = rememberLazyListState()
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScrollbar(
                                        state = listState,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                            alpha = 0.4f
                                        )
                                    ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                items(
                                    libraries.libraries,
                                    key = { it.uniqueId }
                                ) { library: Library ->
                                    LibraryListItem(
                                        library = library,
                                        expanded = expandedLibraries[library.uniqueId] == true,
                                        onToggleExpanded = {
                                            expandedLibraries[library.uniqueId] =
                                                expandedLibraries[library.uniqueId] != true
                                        },
                                        onLinkClick = { url -> openUrl(context, url) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        DisableSelection {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Close")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryListItem(
    library: Library,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onLinkClick: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpanded),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = library.name.ifBlank { library.uniqueId },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (expanded) {
                ExpandedLibraryView(library = library, onLinkClick = onLinkClick)
            } else {
                ConciseLibraryView(library = library)
            }
        }
    }
}

@Composable
private fun ConciseLibraryView(library: Library) {
    library.artifactVersion?.takeIf { it.isNotBlank() }?.let { version ->
        DetailText("Version: $version")
    }
    LicenseText(library.licenses)
}

@Composable
private fun ExpandedLibraryView(library: Library, onLinkClick: (String) -> Unit) {
    Spacer(modifier = Modifier.height(4.dp))
    DetailText(library.uniqueId)
    library.artifactVersion?.takeIf { it.isNotBlank() }?.let { version ->
        Spacer(modifier = Modifier.height(4.dp))
        DetailText("Version: $version")
    }
    LicenseText(library.licenses)

    library.description?.takeIf { it.isNotBlank() }?.let { description ->
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    library.website?.takeIf { it.isNotBlank() }?.let { url ->
        Spacer(modifier = Modifier.height(4.dp))
        LinkText("Website", url, onLinkClick)
    }
    library.scm?.url?.takeIf { it.isNotBlank() }?.let { url ->
        Spacer(modifier = Modifier.height(4.dp))
        LinkText("Source", url, onLinkClick)
    }
    library.organization?.let { organization ->
        Spacer(modifier = Modifier.height(4.dp))
        DetailText("Organization: ${organization.name}")
        organization.url?.takeIf { it.isNotBlank() }?.let { url ->
            LinkText("Organization", url, onLinkClick)
        }
    }
    if (library.developers.isNotEmpty()) {
        val developerNames = library.developers.joinToString(", ") { it.name.orEmpty() }
        if (developerNames.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            DetailText("Developers: $developerNames")
        }
    }
}

@Composable
private fun DetailText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = modifier
    )
}

@Composable
private fun LinkText(label: String, url: String, onLinkClick: (String) -> Unit) {
    val displayUrl = normalizeWebUrl(url) ?: url
    LabeledLink(
        label = label,
        url = displayUrl,
        onLinkClick = onLinkClick,
        textStyle = MaterialTheme.typography.labelSmall
    )
}

@Composable
private fun LabeledLink(
    label: String,
    url: String,
    onLinkClick: (String) -> Unit,
    textStyle: TextStyle = MaterialTheme.typography.labelSmall
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            style = textStyle,
            color = MaterialTheme.colorScheme.outline
        )
        Text(
            text = url,
            style = textStyle,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .weight(1f, fill = false)
                .clickable { onLinkClick(url) }
        )
    }
}

@Composable
private fun LicenseText(licenses: Set<License>) {
    val licenseNamesStr = licenses.joinToString(", ") { it.name }
    if (licenseNamesStr.isNotEmpty()) {
        DetailText("License: $licenseNamesStr")
    }
}

private fun Modifier.verticalScrollbar(
    state: LazyListState,
    color: Color,
    width: Dp = 4.dp
): Modifier = drawWithContent {
    drawContent()
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo.size
    if (total > visible && total > 0) {
        val thumbHeight =
            (size.height * (visible.toFloat() / total)).coerceAtLeast(24.dp.toPx())
        val maxScroll = (total - visible).coerceAtLeast(1)
        val fraction =
            (state.firstVisibleItemIndex.toFloat() / maxScroll).coerceIn(0f, 1f)
        val offsetY = (size.height - thumbHeight) * fraction
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width - width.toPx(), offsetY),
            size = Size(width.toPx(), thumbHeight),
            cornerRadius = CornerRadius(width.toPx() / 2f)
        )
    }
}

private fun normalizeWebUrl(url: String): String? {
    var candidate = url.trim()
    if (candidate.startsWith("scm:git:", ignoreCase = true)) {
        candidate = candidate.substring("scm:git:".length)
    }
    if (candidate.startsWith("git+", ignoreCase = true)) {
        candidate = candidate.substring("git+".length)
    }

    if (candidate.startsWith("http://", ignoreCase = true) ||
        candidate.startsWith("https://", ignoreCase = true)
    ) {
        return candidate
    }

    val hostAndPath = when {
        candidate.startsWith("git://", ignoreCase = true) ->
            candidate.substring("git://".length)
        candidate.startsWith("ssh://git@", ignoreCase = true) ->
            candidate.substring("ssh://git@".length)
        candidate.startsWith("git@", ignoreCase = true) -> {
            val separatorIndex = candidate.indexOf(':')
            if (separatorIndex <= "git@".length) {
                return null
            }
            candidate.substring("git@".length, separatorIndex) + "/" +
                candidate.substring(separatorIndex + 1)
        }
        else -> return null
    }

    return "https://" + hostAndPath.trimEnd { it == '/' }.removeSuffix(".git")
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
