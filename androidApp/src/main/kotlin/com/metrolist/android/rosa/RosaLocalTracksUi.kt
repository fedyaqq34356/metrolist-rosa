package com.metrolist.android.rosa

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.metrolist.android.rosa.RosaLocalTracks.artistLine
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.rosa_add_tracks
import com.metrolist.shared.generated.resources.rosa_import_failed
import com.metrolist.shared.generated.resources.rosa_my_tracks
import com.metrolist.shared.generated.resources.rosa_my_tracks_empty
import com.metrolist.shared.generated.resources.rosa_track_album
import com.metrolist.shared.generated.resources.rosa_track_artist
import com.metrolist.shared.generated.resources.rosa_track_cover
import com.metrolist.shared.generated.resources.rosa_track_edit
import com.metrolist.shared.generated.resources.rosa_track_remove
import com.metrolist.shared.generated.resources.rosa_track_remove_confirm
import com.metrolist.shared.generated.resources.rosa_track_title
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.rosa.RosaDefaultAccent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private val EditorSurface = Color(0xFF1C1517)
private val FieldInk = Color.White

/** Opens the system file picker for audio and imports what was picked; a single file opens straight in the editor. */
@Composable
fun rememberRosaTrackImporter(
    database: MusicDatabase,
    onImportedOne: (songId: String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
            scope.launch {
                val imported =
                    uris.mapNotNull { uri ->
                        try {
                            RosaLocalTracks.import(context, database, uri)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            val name = uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString()
                            Toast.makeText(context, getString(Res.string.rosa_import_failed, name), Toast.LENGTH_LONG).show()
                            null
                        }
                    }
                imported.singleOrNull()?.let { onImportedOne(it.songId) }
            }
        }
    return { launcher.launch(arrayOf("audio/*")) }
}

@Composable
fun RosaMyTracksHeader(
    empty: Boolean,
    onAdd: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.rosa_my_tracks),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.weight(1f),
            )
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAdd)
                    .background(RosaDefaultAccent.copy(alpha = 0.16f))
                    .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MetrolistIcons.Filled.Add, null, tint = RosaDefaultAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.rosa_add_tracks), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RosaDefaultAccent)
            }
        }
        if (empty) {
            Text(
                text = stringResource(Res.string.rosa_my_tracks_empty),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.42f),
                modifier = Modifier.padding(top = 8.dp, end = 8.dp),
            )
        }
    }
}

/** Title, artist, album and cover of one imported track, with removal behind a confirmation. */
@Composable
fun RosaTrackEditor(
    database: MusicDatabase,
    song: Song,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(song.id) { mutableStateOf(song.song.title) }
    var artist by rememberSaveable(song.id) { mutableStateOf(song.artistLine()) }
    var album by rememberSaveable(song.id) { mutableStateOf(song.song.albumName.orEmpty()) }
    var cover by rememberSaveable(song.id) { mutableStateOf<Uri?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) cover = uri }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            text = { Text(stringResource(Res.string.rosa_track_remove_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    scope.launch {
                        RosaLocalTracks.remove(context, database, song.id)
                        onDismiss()
                    }
                }) { Text(stringResource(Res.string.rosa_track_remove), color = RosaDefaultAccent) }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(EditorSurface)
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
        ) {
            Text(stringResource(Res.string.rosa_track_edit), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(18.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    val shown = cover?.toString() ?: song.song.thumbnailUrl
                    if (shown != null) {
                        AsyncImage(url = shown, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(160.dp))
                    } else {
                        Icon(MetrolistIcons.Outlined.MusicNote, null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                    }
                }
                TextButton(onClick = { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(MetrolistIcons.Outlined.Image, null, tint = RosaDefaultAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.rosa_track_cover), color = RosaDefaultAccent)
                }
            }
            EditorField(title, { title = it }, stringResource(Res.string.rosa_track_title))
            EditorField(artist, { artist = it }, stringResource(Res.string.rosa_track_artist))
            EditorField(album, { album = it }, stringResource(Res.string.rosa_track_album))
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { confirmRemove = true }) {
                    Icon(MetrolistIcons.Outlined.Delete, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.rosa_track_remove), color = Color.White.copy(alpha = 0.55f))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel), color = Color.White.copy(alpha = 0.7f)) }
                TextButton(
                    enabled = title.isNotBlank() && !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            try {
                                RosaLocalTracks.update(context, database, song.id, title.trim(), artist.trim(), album.trim(), cover)
                                onDismiss()
                            } finally {
                                saving = false
                            }
                        }
                    },
                ) { Text(stringResource(Res.string.save), color = RosaDefaultAccent, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = FieldInk,
                unfocusedTextColor = FieldInk,
                focusedBorderColor = RosaDefaultAccent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                focusedLabelColor = RosaDefaultAccent,
                unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                cursorColor = RosaDefaultAccent,
            ),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}
