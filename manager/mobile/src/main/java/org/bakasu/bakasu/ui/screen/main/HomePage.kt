package org.bakasu.bakasu.ui.screen.main

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.twotone.Image
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.PowerSettingsNew
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.VerifiedUser
import androidx.compose.material.icons.twotone.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yalantis.ucrop.UCrop
import java.io.File
import org.bakasu.bakasu.Natives.KernelPatchImplementation
import org.bakasu.bakasu.R
import org.bakasu.bakasu.magica.MagicaService
import org.bakasu.bakasu.ui.component.KsuIsValid
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.screen.themeSettings.crop.BackgroundCropActivity
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.viewmodel.HomeUiAction
import org.bakasu.bakasu.ui.viewmodel.HomeUiEvent
import org.bakasu.bakasu.ui.viewmodel.HomeUiState
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Clean Kaorios/WaguriSU-style home: two-tone header with circular action pills,
 * hero card with tappable avatar, kernel-mode badge (GKI / LKM / KPM),
 * side-by-side version & SELinux pills, custom header/background image picker,
 * frosted tap-to-copy info cards, and unified support/learn-more cards.
 */
private object Bento {
    val AccentDark = Color(0xFF8BB8F8)
    val AccentLight = Color(0xFF2B7FD9)
    val IceTint = Color(0xFFD7ECF4)
    val BadgeBg = Color(0xFF0A0B0F)
    val PowerRed = Color(0xFFDC3545)

    val HorizontalPadding = 16.dp
    val GridSpacing = 12.dp
    val HeroMinHeight = 216.dp
    val CardShape = RoundedCornerShape(28.dp)
    val AvatarShape = RoundedCornerShape(16.dp)

    val HeroTitleBrush = Brush.linearGradient(listOf(Color.White, IceTint))
    val GlassTitleBrush = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF334155)))
    val HeroBorderBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.25f), AccentLight.copy(alpha = 0.20f)),
    )
    val HeroScrimBrush = Brush.verticalGradient(
        0.0f to Color.Black.copy(alpha = 0.20f),
        0.45f to Color.Black.copy(alpha = 0.26f),
        1.0f to Color.Black.copy(alpha = 0.56f),
    )
    val GlassScrimBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.10f),
        0.55f to Color.Black.copy(alpha = 0.08f),
        1.0f to Color.Black.copy(alpha = 0.32f),
    )
    val HeroBaseBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0E162B),
            Color(0xFF172647),
            Color(0xFF233961),
            Color(0xFF121824),
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 700f),
    )
    val HeroGlowTopBrush = Brush.radialGradient(
        colors = listOf(Color(0xFF8BB8F8).copy(alpha = 0.28f), Color.Transparent),
        center = Offset(760f, 100f),
        radius = 520f,
    )
    val HeroGlowBottomBrush = Brush.radialGradient(
        colors = listOf(Color(0xFFD7ECF4).copy(alpha = 0.16f), Color.Transparent),
        center = Offset(120f, 540f),
        radius = 480f,
    )

    const val AVATAR_FILE = "home_avatar.png"
    const val HEADER_FILE = "home_header.png"
    const val BACKGROUND_FILE = "home_background.png"
}

private data class InfoRowItem(
    val label: String,
    val value: String,
    val isMonospace: Boolean = false,
    val isStacked: Boolean = false,
    val badgeColor: Color? = null,
)

@Composable
private fun rememberHomeImage(context: Context, name: String, version: Int, themeVersion: Int): ImageBitmap? = remember(version, themeVersion, context) {
    val file = File(context.filesDir, name)
    if (file.isFile) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
}

private fun saveHomeImage(context: Context, uri: Uri, name: String): Boolean {
    return runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching false
        input.use { stream ->
            val bytes = stream.readBytes()
            if (bytes.isEmpty()) return@use false
            File(context.filesDir, name).writeBytes(bytes)
            true
        }
    }.getOrDefault(false)
}

private fun createHeaderCropUris(context: Context, sourceUri: Uri): Pair<Uri, Uri>? {
    val bytes = runCatching {
        context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
    }.getOrNull() ?: return null
    if (bytes.isEmpty()) return null
    val input = File(context.cacheDir, "home_header_crop_in").apply {
        delete()
        writeBytes(bytes)
    }
    val output = File(context.cacheDir, "home_header_crop_out.jpg").apply {
        delete()
        createNewFile()
    }
    val authority = "${context.packageName}.fileprovider"
    return FileProvider.getUriForFile(context, authority, input) to
        FileProvider.getUriForFile(context, authority, output)
}

private fun homeThemePrefs(context: Context): Pair<Int?, Float?> {
    val prefs = context.getSharedPreferences("home_theme", Context.MODE_PRIVATE)
    val color = prefs.getInt("key_color", -1).takeIf { it >= 0 }
    val alpha = prefs.getFloat("card_alpha", -1f).takeIf { it >= 0f }
    return color to alpha
}

@Composable
private fun bentoCardColors(): Pair<Color, Color> {
    val context = LocalContext.current
    val (keyColor, alphaOverride) = homeThemePrefs(context)
    val dark = isSystemInDarkTheme()
    val base = if (keyColor != null) {
        lerp(MaterialTheme.colorScheme.surfaceContainer, Color(keyColor), 0.14f)
    } else {
        if (dark) Color(0xFF141820) else Color(0xFFF6F8FC)
    }
    val alpha = alphaOverride ?: if (dark) 0.72f else 0.80f
    return Pair(
        base.copy(alpha = alpha),
        if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
    )
}

@Composable
private fun TopActionCircle(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val circleBg = if (dark) Color(0xFF1B2233) else Color.White.copy(alpha = 0.96f)
    val circleBorder = if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    Box(
        modifier = Modifier
            .size(52.dp)
            .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.06f))
            .clip(CircleShape)
            .background(circleBg)
            .border(0.75.dp, circleBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun HomePage(
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val viewModel = koinViewModel<HomeViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.dispatch(HomeUiAction.AwaitInitialData)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeUiEvent.Error -> if (event.message.isNotBlank()) {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ReportDrawnWhen { uiState.isInitialDataLoaded }

    val navigator = LocalNavigator.current
    val loadingDialog = rememberLoadingDialog()

    var avatarVersion by remember { mutableStateOf(0) }
    var headerVersion by remember { mutableStateOf(0) }
    var backgroundVersion by remember { mutableStateOf(0) }
    var pickTarget by remember { mutableStateOf("") }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var showThemeStore by remember { mutableStateOf(false) }
    var themeVersion by remember { mutableIntStateOf(0) }
    var cropHeader by remember { mutableStateOf(true) }

    val avatarBitmap = rememberHomeImage(context, Bento.AVATAR_FILE, avatarVersion, themeVersion)
    val headerBitmap = rememberHomeImage(context, Bento.HEADER_FILE, headerVersion, themeVersion)
    val backgroundBitmap = rememberHomeImage(context, Bento.BACKGROUND_FILE, backgroundVersion, themeVersion)
    val glassHeader = remember(themeVersion) {
        context.getSharedPreferences("home_theme", Context.MODE_PRIVATE)
            .getBoolean("header_glass", false)
    }

    val cropLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val output = result.data?.let(UCrop::getOutput)
            if (output != null && saveHomeImage(context, output, Bento.HEADER_FILE)) {
                headerVersion++
                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to save crop", Toast.LENGTH_SHORT).show()
            }
        } else if (result.resultCode == UCrop.RESULT_ERROR) {
            Toast.makeText(context, "Crop failed", Toast.LENGTH_SHORT).show()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && pickTarget.isNotEmpty()) {
            if (pickTarget == Bento.HEADER_FILE && cropHeader) {
                val uris = createHeaderCropUris(context, uri)
                if (uris != null) {
                    val intent = Intent(context, BackgroundCropActivity::class.java).apply {
                        putExtra(UCrop.EXTRA_INPUT_URI, uris.first)
                        putExtra(UCrop.EXTRA_OUTPUT_URI, uris.second)
                        putExtra(UCrop.EXTRA_ASPECT_RATIO_X, 16f)
                        putExtra(UCrop.EXTRA_ASPECT_RATIO_Y, 10f)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    }
                    cropLauncher.launch(intent)
                } else {
                    Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            } else {
                val ok = saveHomeImage(context, uri, pickTarget)
                if (ok) {
                    when (pickTarget) {
                        Bento.AVATAR_FILE -> avatarVersion++
                        Bento.HEADER_FILE -> headerVersion++
                        Bento.BACKGROUND_FILE -> backgroundVersion++
                    }
                    Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            }
        }
        pickTarget = ""
    }

    fun pickImage(target: String) {
        showCustomizeDialog = false
        pickTarget = target
        imagePicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Home appearance") },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Switch(checked = cropHeader, onCheckedChange = { cropHeader = it })
                        Text("Crop header picture (16:10)")
                    }
                    TextButton(onClick = { pickImage(Bento.HEADER_FILE) }) {
                        Text("Change header picture")
                    }
                    TextButton(onClick = { pickImage(Bento.BACKGROUND_FILE) }) {
                        Text("Change background picture")
                    }
                    TextButton(onClick = { pickImage(Bento.AVATAR_FILE) }) {
                        Text("Change avatar")
                    }
                    TextButton(onClick = {
                        listOf(Bento.AVATAR_FILE, Bento.HEADER_FILE, Bento.BACKGROUND_FILE)
                            .forEach { File(context.filesDir, it).delete() }
                        avatarVersion++
                        headerVersion++
                        backgroundVersion++
                        showCustomizeDialog = false
                    }) {
                        Text("Reset to default")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isSystemInDarkTheme()) {
                            Color.Black.copy(alpha = 0.40f)
                        } else {
                            Color.White.copy(alpha = 0.30f)
                        },
                    ),
            )
        }

        Scaffold(
            topBar = {
                BentoTopBar(
                    uiState = uiState,
                    themeVersion = themeVersion,
                    onReboot = { viewModel.dispatch(HomeUiAction.Reboot(it)) },
                    onThemeStore = { showThemeStore = true },
                    onCustomize = { showCustomizeDialog = true },
                )
            },
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
            snackbarHost = {
                SwipeableSnackbarHost(
                    modifier = Modifier.padding(bottom = bottomPadding),
                    hostState = LocalSnackbarHost.current,
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Bento.HorizontalPadding,
                    end = Bento.HorizontalPadding,
                    top = innerPadding.calculateTopPadding() + 4.dp,
                    bottom = maxOf(innerPadding.calculateBottomPadding(), bottomPadding) + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(Bento.GridSpacing),
            ) {
                if (uiState.isCoreDataLoaded) {
                    item {
                        BentoHeroCard(
                            uiState = uiState,
                            avatarBitmap = avatarBitmap,
                            headerBitmap = headerBitmap,
                            glassHeader = glassHeader,
                            onClickAvatar = { pickImage(Bento.AVATAR_FILE) },
                            onClickInstall = {
                                if (uiState.systemStatus.isLateLoadMode) return@BentoHeroCard
                                navigator.push(Route.Install(preselectedKernelUri = null))
                            },
                            onClickJailbreak = {
                                loadingDialog.showLoading()
                                context.startService(Intent(context, MagicaService::class.java))
                            },
                        )
                    }
                }

                if (uiState.isExtendedDataLoaded) {
                    item { BentoInfoCards(uiState = uiState, themeVersion = themeVersion) }
                }

                if (!uiState.isSimpleMode) {
                    item { DonateCard(uiState.showHomeCardIcons, themeVersion) }
                    item { LearnMoreCard(uiState.showHomeCardIcons, themeVersion) }
                }
            }
        }

        if (showThemeStore) {
            ThemeStoreOverlay(onDismiss = {
                showThemeStore = false
                themeVersion++
            })
        }
    }
}

@Composable
private fun BentoTopBar(
    uiState: HomeUiState,
    themeVersion: Int,
    onReboot: (String) -> Unit,
    onThemeStore: () -> Unit,
    onCustomize: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val appName = stringResource(R.string.app_name)
    val accent = if (isSystemInDarkTheme()) Bento.AccentDark else Bento.AccentLight
    val iconTint = MaterialTheme.colorScheme.onSurface

    val styledTitle = remember(appName, accent) {
        buildAnnotatedString {
            if (appName.endsWith("SU", ignoreCase = true) && appName.length > 2) {
                append(appName.dropLast(2))
                withStyle(SpanStyle(color = accent)) {
                    append(appName.takeLast(2))
                }
            } else {
                append(appName)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(horizontal = Bento.HorizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = styledTitle,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.8).sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (uiState.isCoreDataLoaded) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopActionCircle(onClick = onThemeStore) {
                    Icon(
                        imageVector = Icons.TwoTone.Palette,
                        contentDescription = "Theme Store",
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                TopActionCircle(onClick = onCustomize) {
                    Icon(
                        imageVector = Icons.TwoTone.Image,
                        contentDescription = "Change header picture",
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                if (uiState.systemInfo.susfsVersionSupported && uiState.systemStatus.isFullFeatured) {
                    TopActionCircle(
                        onClick = { navigator.push(Route.SuSFSConfig) },
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.Tune,
                            contentDescription = stringResource(R.string.susfs_config_setting_title),
                            tint = iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                var showDropdown by remember { mutableStateOf(false) }
                KsuIsValid(uiState.systemStatus) {
                    if (uiState.systemStatus.isRootAvailable) {
                        Box {
                            TopActionCircle(
                                onClick = { showDropdown = true },
                            ) {
                                Icon(
                                    imageVector = Icons.TwoTone.PowerSettingsNew,
                                    contentDescription = stringResource(R.string.reboot),
                                    tint = Bento.PowerRed,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            DropdownMenuPopup(
                                expanded = showDropdown,
                                onDismissRequest = { showDropdown = false },
                            ) {
                                DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
                                    val pm = LocalContext.current.getSystemService(Context.POWER_SERVICE) as PowerManager?
                                    var methods = mapOf(
                                        R.string.reboot to "",
                                        R.string.reboot_soft to "soft_reboot",
                                        R.string.reboot_recovery to "recovery",
                                        R.string.reboot_bootloader to "bootloader",
                                        R.string.reboot_download to "download",
                                        R.string.reboot_edl to "edl",
                                    )
                                    @Suppress("DEPRECATION")
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                                        methods = methods + (R.string.reboot_userspace to "userspace")
                                    }
                                    RebootDropdownItems(methods, onReboot)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun kernelModeBadge(uiState: HomeUiState): String {
    val status = uiState.systemStatus
    return when {
        status.kernelPatchImplementation != KernelPatchImplementation.NONE -> "KPM"
        status.lkmMode == true -> "LKM"
        else -> "GKI"
    }
}

@Composable
private fun BentoHeroCard(
    uiState: HomeUiState,
    avatarBitmap: ImageBitmap?,
    headerBitmap: ImageBitmap?,
    glassHeader: Boolean,
    onClickAvatar: () -> Unit,
    onClickInstall: () -> Unit,
    onClickJailbreak: () -> Unit,
) {
    val status = uiState.systemStatus
    val working = status.ksuVersion != null
    val badgeText = kernelModeBadge(uiState)
    val dotColor = when {
        !working || status.isLateLoadMode -> Color(0xFFFF6B6B)
        status.isSafeMode -> Color(0xFFF5B041)
        else -> Color(0xFF4ADE80)
    }
    val versionPill = if (working) {
        "v${status.ksuVersion}-${status.kernelUAPIVersion ?: 1}"
    } else {
        "v${uiState.systemInfo.managerVersion.first}"
    }
    val bigTitle = when {
        working -> stringResource(R.string.home_working)
        status.kernelVersion.isGKI() -> stringResource(R.string.home_not_installed)
        else -> stringResource(R.string.home_unsupported)
    }
    val selinuxText = uiState.systemInfo.selinuxStatus.ifBlank { "Unknown" }
    val isEnforcing = selinuxText.equals("Enforcing", ignoreCase = true)
    val selinuxColor = if (isEnforcing) Color(0xFF4ADE80) else Color(0xFFF5B041)
    val metaLine = "SELinux: $selinuxText"
    val glassTitleShadow = Shadow(Color.White.copy(alpha = 0.55f), Offset(0f, 1f), 6f)
    val heroTitleShadow = Shadow(Bento.BadgeBg.copy(alpha = 0.55f), Offset(0f, 2f), 10f)

    Column(verticalArrangement = Arrangement.spacedBy(Bento.GridSpacing)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Bento.HeroMinHeight)
                .clip(Bento.CardShape)
                .clickable(
                    enabled = !status.isLateLoadMode && (!working || status.kernelVersion.isGKI()),
                    onClick = onClickInstall,
                ),
        ) {
            if (!glassHeader) {
                Box(Modifier.matchParentSize().background(Bento.HeroBaseBrush))
                Box(Modifier.matchParentSize().background(Bento.HeroGlowTopBrush))
                Box(Modifier.matchParentSize().background(Bento.HeroGlowBottomBrush))
            }
            if (headerBitmap != null) {
                Image(
                    bitmap = headerBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Box(
                Modifier.matchParentSize().background(
                    if (glassHeader) Bento.GlassScrimBrush else Bento.HeroScrimBrush,
                ),
            )
            if (!working) {
                Box(
                    Modifier.matchParentSize().border(
                        1.5.dp,
                        Bento.IceTint.copy(alpha = 0.45f),
                        Bento.CardShape,
                    ),
                )
            } else {
                Box(Modifier.matchParentSize().border(0.75.dp, Bento.HeroBorderBrush, Bento.CardShape))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Bento.HeroMinHeight)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Baris atas: Avatar di kiri, Badge GKI/LKM/KPM di kanan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!working) {
                        Text(
                            text = "⚠  ${stringResource(R.string.home_click_to_install)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFFF8A80),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(Bento.AvatarShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), Bento.AvatarShape)
                                .clickable(onClick = onClickAvatar),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = "Change avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(Bento.AvatarShape),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_launcher_foreground),
                                    contentDescription = "Change avatar",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Bento.BadgeBg.copy(alpha = 0.45f))
                            .border(0.75.dp, Bento.IceTint.copy(alpha = 0.28f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(dotColor))
                        Text(
                            text = badgeText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }

                // Judul status utama (Working)
                Text(
                    text = bigTitle,
                    modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                    style = TextStyle(
                        brush = if (glassHeader) Bento.GlassTitleBrush else Bento.HeroTitleBrush,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = if (glassHeader) glassTitleShadow else heroTitleShadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Baris bawah: Pill Versi & Pill SELinux berdampingan
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = versionPill,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(selinuxColor.copy(alpha = 0.16f))
                            .border(0.75.dp, selinuxColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.VerifiedUser,
                            contentDescription = null,
                            tint = selinuxColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = metaLine,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.95f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (!working && status.kernelVersion.isGKI() && status.isSELinuxPermissive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(
                        if (isSystemInDarkTheme()) Bento.AccentDark else Bento.AccentLight,
                    )
                    .clickable(onClick = onClickJailbreak)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.home_jailbreak),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
    }
}

private fun formatManagerVersion(version: Triple<String, Int, Int>): String {
    val (rawName, code, uapi) = version
    val displayName = if (rawName.matches(Regex("^[0-9a-fA-F]{7,40}$"))) "v1.0.0+" else rawName
    return "$displayName ($code-$uapi)"
}

@Composable
private fun BentoInfoCards(uiState: HomeUiState, themeVersion: Int) {
    val info = uiState.systemInfo
    val managerVersion = formatManagerVersion(info.managerVersion)
    val seccompDisplay = when (info.seccompStatus) {
        -1 -> stringResource(R.string.seccomp_status_not_supported)
        0 -> stringResource(R.string.seccomp_status_disabled)
        1 -> stringResource(R.string.seccomp_status_strict)
        2 -> stringResource(R.string.seccomp_status_filter)
        else -> stringResource(R.string.seccomp_status_unknown)
    }

    val selinuxColor = if (info.selinuxStatus.equals("Enforcing", ignoreCase = true)) {
        Color(0xFF22C55E)
    } else {
        Color(0xFFF59E0B)
    }

    Column(verticalArrangement = Arrangement.spacedBy(Bento.GridSpacing)) {
        BentoInfoCard(
            themeVersion = themeVersion,
            rows = listOf(
                InfoRowItem(
                    label = stringResource(R.string.home_manager_version),
                    value = managerVersion,
                    isMonospace = true,
                ),
                InfoRowItem(
                    label = stringResource(R.string.home_device_model),
                    value = info.deviceModel,
                ),
                InfoRowItem(
                    label = stringResource(R.string.home_kernel),
                    value = info.kernelRelease,
                    isMonospace = true,
                    isStacked = true,
                ),
                InfoRowItem(
                    label = "Fingerprint",
                    value = Build.FINGERPRINT,
                    isMonospace = true,
                    isStacked = true,
                ),
            ),
        )
        BentoInfoCard(
            themeVersion = themeVersion,
            rows = listOf(
                InfoRowItem(
                    label = stringResource(R.string.home_selinux_status),
                    value = info.selinuxStatus,
                    badgeColor = selinuxColor,
                ),
                InfoRowItem(
                    label = stringResource(R.string.home_seccomp_status),
                    value = seccompDisplay,
                    badgeColor = if (info.seccompStatus == 2) Color(0xFF3B82F6) else null,
                ),
            ),
        )
    }
}

@Composable
private fun BentoInfoCard(rows: List<InfoRowItem>, themeVersion: Int) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val (container, border) = key(themeVersion) { bentoCardColors() }

    fun copyValue(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Bento.CardShape)
            .background(container)
            .border(0.75.dp, border, Bento.CardShape),
    ) {
        rows.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = border,
                )
            }

            if (item.isStacked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { copyValue(item.label, item.value) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = item.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = item.value,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable { copyValue(item.label, item.value) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = item.label,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (item.badgeColor != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(item.badgeColor.copy(alpha = 0.16f))
                                .border(0.75.dp, item.badgeColor.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = item.value,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = item.badgeColor,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Text(
                            text = item.value,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(start = 12.dp),
                            fontSize = 12.5.sp,
                            fontFamily = if (item.isMonospace) FontFamily.Monospace else FontFamily.Default,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RebootDropdownItems(
    items: Map<Int, String>,
    onReboot: (String) -> Unit,
) {
    items.entries.forEachIndexed { index, (id, reason) ->
        DropdownMenuItem(
            shape = MenuDefaults.itemShape(index, items.size).shape,
            text = { Text(stringResource(id)) },
            onClick = { onReboot(reason) },
        )
    }
}

@Composable
fun LearnMoreCard(showIcon: Boolean, themeVersion: Int = 0) {
    val uriHandler = LocalUriHandler.current
    val url = stringResource(R.string.home_learn_kernelsu_url)
    val (container, border) = key(themeVersion) { bentoCardColors() }
    val accent = if (isSystemInDarkTheme()) Bento.AccentDark else Bento.AccentLight

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Bento.CardShape)
            .background(container)
            .border(0.75.dp, border, Bento.CardShape)
            .clickable { uriHandler.openUri(url) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showIcon) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.TwoTone.MenuBook,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.home_learn_kernelsu),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.home_click_to_learn_kernelsu),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DonateCard(showIcon: Boolean, themeVersion: Int = 0) {
    val uriHandler = LocalUriHandler.current
    val supportUrl = stringResource(R.string.home_support_url)
    val (container, border) = key(themeVersion) { bentoCardColors() }
    val accent = if (isSystemInDarkTheme()) Bento.AccentDark else Bento.AccentLight

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Bento.CardShape)
            .background(container)
            .border(0.75.dp, border, Bento.CardShape)
            .clickable { uriHandler.openUri(supportUrl) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showIcon) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.TwoTone.VolunteerActivism,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.home_support_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.home_support_content),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(
                text = "Donate",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
    }
}
