package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CaptainDocSlot
import com.example.data.CaptainDocsStore
import com.example.data.CaptainDocsSummary
import com.example.ui.theme.CoalBorder
import com.example.ui.theme.CoalCard
import com.example.ui.theme.CoalElevated
import com.example.ui.theme.CoalSurface
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeContainer
import com.example.ui.theme.EmberOrangeGlow
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptainDocumentsSection(
    docsStore: CaptainDocsStore,
    summary: CaptainDocsSummary,
    onSummaryChanged: (CaptainDocsSummary) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = com.example.ui.i18n.LocalAppStrings.current

    var activeSheetSlot by remember { mutableStateOf<CaptainDocSlot?>(null) }
    var targetCaptureSlot by remember { mutableStateOf<CaptainDocSlot?>(null) }
    var inlineFeedback by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        val slot = targetCaptureSlot ?: return@rememberLauncherForActivityResult
        targetCaptureSlot = null
        if (bitmap == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = docsStore.saveBitmap(slot, bitmap)
            saved.onSuccess {
                val updated = docsStore.loadSummary()
                inlineFeedback = null
                onSummaryChanged(updated)
            }.onFailure { err ->
                inlineFeedback = err.message ?: "Could not save captured photo."
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && targetCaptureSlot != null) {
            cameraLauncher.launch(null)
        } else {
            targetCaptureSlot = null
            inlineFeedback = "Camera permission denied. You can still choose a photo from Gallery."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = targetCaptureSlot ?: return@rememberLauncherForActivityResult
        targetCaptureSlot = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = docsStore.saveFromUri(context, slot, uri)
            saved.onSuccess {
                val updated = docsStore.loadSummary()
                inlineFeedback = null
                onSummaryChanged(updated)
            }.onFailure { err ->
                inlineFeedback = err.message ?: "Could not load selected image."
            }
        }
    }

    fun launchCamera(slot: CaptainDocSlot) {
        activeSheetSlot = null
        targetCaptureSlot = slot
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery(slot: CaptainDocSlot) {
        activeSheetSlot = null
        targetCaptureSlot = slot
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.docsHeaderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.docsHeaderSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (summary.allUploaded) SignalGreenContainer else EmberOrangeContainer,
                    border = BorderStroke(
                        1.dp,
                        if (summary.allUploaded) SignalGreen.copy(alpha = 0.6f) else EmberOrange.copy(alpha = 0.6f)
                    )
                ) {
                    Text(
                        text = "${summary.count} / ${summary.total}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (summary.allUploaded) SignalGreen else EmberOrangeGlow,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { summary.count.toFloat() / summary.total.toFloat() },
            color = if (summary.allUploaded) SignalGreen else EmberOrange,
            trackColor = CoalElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp))
        )

        // Selfie Hero Card
        SelfieUploadCard(
            bitmap = summary.previews[CaptainDocSlot.SELFIE],
            onClick = { activeSheetSlot = CaptainDocSlot.SELFIE },
            onRemove = {
                scope.launch {
                    docsStore.remove(CaptainDocSlot.SELFIE)
                    onSummaryChanged(docsStore.loadSummary())
                }
            }
        )

        // National ID (Front & Back)
        Text(
            text = strings.nationalIdSection,
            style = MaterialTheme.typography.labelMedium,
            color = EmberOrangeGlow
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DocumentSlotCard(
                slot = CaptainDocSlot.ID_FRONT,
                shortLabel = strings.idFront,
                helperLabel = strings.idFrontSub,
                icon = Icons.Rounded.Badge,
                bitmap = summary.previews[CaptainDocSlot.ID_FRONT],
                onClick = { activeSheetSlot = CaptainDocSlot.ID_FRONT },
                onRemove = {
                    scope.launch {
                        docsStore.remove(CaptainDocSlot.ID_FRONT)
                        onSummaryChanged(docsStore.loadSummary())
                    }
                },
                modifier = Modifier.weight(1f)
            )
            DocumentSlotCard(
                slot = CaptainDocSlot.ID_BACK,
                shortLabel = strings.idBack,
                helperLabel = strings.idBackSub,
                icon = Icons.Rounded.Badge,
                bitmap = summary.previews[CaptainDocSlot.ID_BACK],
                onClick = { activeSheetSlot = CaptainDocSlot.ID_BACK },
                onRemove = {
                    scope.launch {
                        docsStore.remove(CaptainDocSlot.ID_BACK)
                        onSummaryChanged(docsStore.loadSummary())
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Vehicle License (Front & Back)
        Text(
            text = strings.vehicleLicenseSection,
            style = MaterialTheme.typography.labelMedium,
            color = EmberOrangeGlow
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DocumentSlotCard(
                slot = CaptainDocSlot.LICENSE_FRONT,
                shortLabel = strings.licenseFront,
                helperLabel = strings.licenseFrontSub,
                icon = Icons.Rounded.CreditCard,
                bitmap = summary.previews[CaptainDocSlot.LICENSE_FRONT],
                onClick = { activeSheetSlot = CaptainDocSlot.LICENSE_FRONT },
                onRemove = {
                    scope.launch {
                        docsStore.remove(CaptainDocSlot.LICENSE_FRONT)
                        onSummaryChanged(docsStore.loadSummary())
                    }
                },
                modifier = Modifier.weight(1f)
            )
            DocumentSlotCard(
                slot = CaptainDocSlot.LICENSE_BACK,
                shortLabel = strings.licenseBack,
                helperLabel = strings.licenseBackSub,
                icon = Icons.Rounded.CreditCard,
                bitmap = summary.previews[CaptainDocSlot.LICENSE_BACK],
                onClick = { activeSheetSlot = CaptainDocSlot.LICENSE_BACK },
                onRemove = {
                    scope.launch {
                        docsStore.remove(CaptainDocSlot.LICENSE_BACK)
                        onSummaryChanged(docsStore.loadSummary())
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (inlineFeedback != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SignalRedContainer,
                border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = inlineFeedback.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SignalRed,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Honest storage transparency note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CoalCard)
                .border(1.dp, CoalBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Storage info",
                tint = TextSecondary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.storageNote,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }

    val sheetSlot = activeSheetSlot
    if (sheetSlot != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val hasExisting = sheetSlot in summary.uploadedSlots
        ModalBottomSheet(
            onDismissRequest = { activeSheetSlot = null },
            sheetState = sheetState,
            containerColor = CoalSurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when (sheetSlot) {
                        CaptainDocSlot.SELFIE -> strings.captainSelfie
                        CaptainDocSlot.ID_FRONT -> strings.idFront
                        CaptainDocSlot.ID_BACK -> strings.idBack
                        CaptainDocSlot.LICENSE_FRONT -> strings.licenseFront
                        CaptainDocSlot.LICENSE_BACK -> strings.licenseBack
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when (sheetSlot) {
                        CaptainDocSlot.SELFIE -> strings.selfieEmptySub
                        CaptainDocSlot.ID_FRONT -> strings.idFrontSub
                        CaptainDocSlot.ID_BACK -> strings.idBackSub
                        CaptainDocSlot.LICENSE_FRONT -> strings.licenseFrontSub
                        CaptainDocSlot.LICENSE_BACK -> strings.licenseBackSub
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                SourcePickerRow(
                    icon = Icons.Rounded.CameraAlt,
                    title = if (sheetSlot.isSelfie) strings.takeSelfieCamera else strings.takePhotoCamera,
                    subtitle = "",
                    accentColor = EmberOrangeGlow,
                    testTag = "source_camera_${sheetSlot.fileKey}",
                    onClick = { launchCamera(sheetSlot) }
                )

                SourcePickerRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = strings.chooseGallery,
                    subtitle = "",
                    accentColor = MaterialTheme.colorScheme.onSurface,
                    testTag = "source_gallery_${sheetSlot.fileKey}",
                    onClick = { launchGallery(sheetSlot) }
                )

                if (hasExisting) {
                    SourcePickerRow(
                        icon = Icons.Rounded.Delete,
                        title = strings.removePhoto,
                        subtitle = "",
                        accentColor = SignalRed,
                        testTag = "source_remove_${sheetSlot.fileKey}",
                        onClick = {
                            activeSheetSlot = null
                            scope.launch {
                                docsStore.remove(sheetSlot)
                                onSummaryChanged(docsStore.loadSummary())
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SelfieUploadCard(
    bitmap: android.graphics.Bitmap?,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    val borderColor by animateColorAsState(
        if (bitmap != null) SignalGreen.copy(alpha = 0.65f) else CoalBorder,
        label = "selfieBorder"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CoalCard,
        border = BorderStroke(1.2.dp, borderColor),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .testTag("doc_slot_selfie")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(if (bitmap != null) Color.Transparent else EmberOrangeContainer)
                    .border(
                        width = 1.5.dp,
                        color = if (bitmap != null) SignalGreen else EmberOrange,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Captain selfie preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Face,
                        contentDescription = "Upload selfie",
                        tint = EmberOrangeGlow,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = strings.captainSelfie,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (bitmap != null) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Uploaded",
                            tint = SignalGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = if (bitmap != null) strings.selfieFilledSub else strings.selfieEmptySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (bitmap != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("doc_remove_selfie")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Remove selfie",
                        tint = SignalRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmberOrangeContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Add selfie",
                        tint = EmberOrangeGlow,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentSlotCard(
    slot: CaptainDocSlot,
    shortLabel: String,
    helperLabel: String,
    icon: ImageVector,
    bitmap: android.graphics.Bitmap?,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = com.example.ui.i18n.LocalAppStrings.current
    val uploaded = bitmap != null
    val borderColor by animateColorAsState(
        if (uploaded) SignalGreen.copy(alpha = 0.65f) else CoalBorder,
        label = "docBorder_${slot.fileKey}"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CoalCard,
        border = BorderStroke(1.2.dp, borderColor),
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 126.dp)
            .testTag("doc_slot_${slot.fileKey}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.55f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CoalElevated),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "${slot.title} preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Green check pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(SignalGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Uploaded",
                            tint = Color(0xFF062511),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    // Delete button keeping 48dp touch target
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onRemove)
                            .testTag("doc_remove_${slot.fileKey}"),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC17181B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Remove ${slot.title}",
                                tint = SignalRed,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = slot.title,
                            tint = EmberOrangeGlow,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.tapToUpload,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (uploaded) strings.uploadedTapChange else helperLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uploaded) SignalGreen else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SourcePickerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CoalCard,
        border = BorderStroke(1.dp, CoalBorder),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CoalElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
