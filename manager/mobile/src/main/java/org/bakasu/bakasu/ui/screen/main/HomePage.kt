package org.bakasu.bakasu.ui.screen.main

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import android.widget.Toast
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.twotone.Error
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.PowerSettingsNew
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.BuildConfig
import org.bakasu.bakasu.Natives.KernelPatchImplementation
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.ManagerUpdateChannel
import org.bakasu.bakasu.domain.model.ManagerUpdateInfo
import org.bakasu.bakasu.domain.usecase.EnqueueManagerUpdateUseCase
import org.bakasu.bakasu.magica.MagicaService
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.KsuIsValid
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.component.TopBarIconPill
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.rememberConfirmDialog
import org.bakasu.bakasu.ui.component.rememberLoadingDialog
import org.bakasu.bakasu.ui.component.settings.SegmentedColumn
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.util.LocalPermissionRequestInterface
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.downloader.downloadManagerUpdate
import org.bakasu.bakasu.ui.viewmodel.HomeUiAction
import org.bakasu.bakasu.ui.viewmodel.HomeUiEvent
import org.bakasu.bakasu.ui.viewmodel.HomeUiState
import org.bakasu.bakasu.ui.viewmodel.HomeViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Kaorios bento home layout adapted to BakaSU's own HomeViewModel and resources.
 * Design tokens follow WaguriSU's KaoriosTokens (Kaorios Toolbox v2.0.6.4 MIUIX UI).
 */
private object Bento {
    val AccentDark = Color(0xFF8BB8F8)
    val AccentLight = Color(0xFF4577D2)
    val AccentDeep = Color(0xFF1A42AC)
    val IceTint = Color(0xFFD7ECF4)
    val BadgeBg = Color(0xFF0A0B0F)

    val HorizontalPadding = 16.dp
    val GridSpacing = 12.dp
    val HeroMinHeight = 204.dp
    val TileMinHeight = 108.dp
    val CardShape = RoundedCornerShape(20.dp)
    val AvatarShape = RoundedCornerShape(13.dp)

    val HeroTitleBrush = Brush.linearGradient(listOf(Color.White, IceTint))
    val ProgressBrush = Brush.horizontalGradient(listOf(AccentDeep, AccentLight, IceTint))
    val HeroBorderBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.30f), AccentLight.copy(alpha = 0.24f)),
    )
    val HeroScrimBrush = Brush.verticalGradient(
        0.0f to Color.Black.copy(alpha = 0.22f),
        0.45f to Color.Black.copy(alpha = 0.28f),
        1.0f to Color.Black.copy(alpha = 0.58f),
    )
    val HeroBaseBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF10214A),
            Color(0xFF1A42AC),
            Color(0xFF28559A),
            Color(0xFF111827),
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 700f),
    )
    val HeroGlowTopBrush = Brush.radialGradient(
        colors = listOf(Color(0xFF8BB8F8).copy(alpha = 0.42f), Color.Transparent),
        center = Offset(720f, 120f),
        radius = 560f,
    )
    val HeroGlowBottomBrush = Brush.radialGradient(
        colors = listOf(Color(0xFFD7ECF4).copy(alpha = 0.24f), Color.Transparent),
        center = Offset(120f, 540f),
        radius = 480f,
    )
}

@Composable
private fun bentoAccent(): Color = if (isSystemInDarkTheme()) Bento.AccentDark else Bento.AccentLight

@Composable
private fun bentoCardColors(): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return Pair(
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (dark) 0.48f else 0.62f),
        if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
    )
}

private fun formatBytes(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f GB", gb)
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

    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    val navigator = LocalNavigator.current
    val loadingDialog = rememberLoadingDialog()
    val scope = rememberCoroutineScope()

    val storage = remember(uiState.isExtendedDataLoaded) {
        runCatching {
            val stat = StatFs("/storage/emulated/0")
            val total = stat.totalBytes
            val available = stat.availableBytes
            Triple((total - available).coerceAtLeast(0L), total, available)
        }.getOrDefault(Triple(0L, 0L, 0L))
    }
    val memory = remember(uiState.isExtendedDataLoaded) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        if (am != null) am.getMemoryInfo(info)
        val total = info.totalMem
        val used = (total - info.availMem).coerceAtLeast(0L)
        Pair(used, total)
    }
    val cpuCores = remember { Runtime.getRuntime().availableProcessors() }
    val socName = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else Build.HARDWARE
    }
    val primaryAbi = remember { Build.SUPPORTED_ABIS.firstOrNull().orEmpty() }

    Scaffold(
        topBar = {
            BentoTopBar(
                uiState = uiState,
                onReboot = { viewModel.dispatch(HomeUiAction.Reboot(it)) },
                scrollBehavior = scrollBehavior,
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
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = Bento.HorizontalPadding,
                end = Bento.HorizontalPadding,
                top = 4.dp,
                bottom = bottomPadding + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(Bento.GridSpacing),
        ) {
            item {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (uiState.isCoreDataLoaded) {
                item { BentoWarnings(uiState) }
            }

            if (uiState.isCoreDataLoaded) {
                item {
                    BentoHeroCard(
                        uiState = uiState,
                        onClickInstall = {
                            if (uiState.systemStatus.isLateLoadMode) return@BentoHeroCard
                            navigator.push(Route.Install(preselectedKernelUri = null))
                        },
                    )
                }
            }

            if (uiState.isExtendedDataLoaded) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(Bento.TileMinHeight),
                        horizontalArrangement = Arrangement.spacedBy(Bento.GridSpacing),
                    ) {
                        BentoStorageCard(
                            used = storage.first,
                            total = storage.second,
                            modifier = Modifier.weight(1f),
                        )
                        BentoDeviceCard(
                            deviceName = uiState.systemInfo.deviceModel,
                            androidVersion = uiState.systemInfo.androidVersion,
                            onClick = { navigator.push(Route.About) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(Bento.TileMinHeight),
                        horizontalArrangement = Arrangement.spacedBy(Bento.GridSpacing),
                    ) {
                        BentoTile(
                            icon = Icons.Rounded.Security,
                            label = "Spoof",
                            value = uiState.systemInfo.superuserCount.toString(),
                            subtitle = "Target apps",
                            onClick = { navigator.push(Route.SuperUser) },
                            modifier = Modifier.weight(1f),
                        )
                        BentoTile(
                            icon = Icons.Rounded.Extension,
                            label = "Features",
                            value = uiState.systemInfo.moduleCount.toString(),
                            subtitle = "Enabled",
                            onClick = { navigator.push(Route.Module) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(Bento.TileMinHeight),
                        horizontalArrangement = Arrangement.spacedBy(Bento.GridSpacing),
                    ) {
                        BentoTile(
                            icon = Icons.Rounded.Speed,
                            label = "Processor",
                            value = socName.ifBlank { "Unknown" },
                            subtitle = "$cpuCores cores · $primaryAbi",
                            onClick = { navigator.push(Route.About) },
                            modifier = Modifier.weight(1f),
                        )
                        BentoTile(
                            icon = Icons.Rounded.Memory,
                            label = "RAM",
                            value = formatBytes(memory.first),
                            subtitle = "${formatBytes(memory.second)} · ${if (memory.second > 0) (memory.first * 100 / memory.second) else 0}%",
                            onClick = { navigator.push(Route.About) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    BentoMoreHardwareCard(onClick = { navigator.push(Route.About) })
                }
            }

            item { ManagerUpdateCard(uiState.stableManagerUpdate) }
            item { ManagerUpdateCard(uiState.betaManagerUpdate) }

            if (!uiState.isSimpleMode) {
                item { DonateCard(uiState.showHomeCardIcons) }
                item { LearnMoreCard(uiState.showHomeCardIcons) }
            }

            if (uiState.systemStatus.ksuVersion != null && uiState.systemStatus.isRootAvailable && uiState.systemStatus.isSELinuxPermissive) {
                item {
                    Button(
                        onClick = {
                            loadingDialog.showLoading()
                            context.startService(Intent(context, MagicaService::class.java))
                            scope.launch(Dispatchers.IO) {
                                delay(30_000.milliseconds)
                                withContext(Dispatchers.Main) {
                                    loadingDialog.hide()
                                    Toast.makeText(context, R.string.jailbreak_timeout, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.home_jailbreak))
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoWarnings(uiState: HomeUiState) {
    val navigator = LocalNavigator.current
    val status = uiState.systemStatus
    if (status.isManager && !status.isFullFeatured) {
        val msg = if ((status.kernelUAPIVersion ?: 1) > status.managerUAPIVersion) {
            R.string.require_manager_version
        } else if (status.lkmMode == true) {
            R.string.require_kernel_version
        } else {
            R.string.require_kernel_version_gki
        }
        WarningCard(
            message = stringResource(msg),
            icon = { Icon(Icons.TwoTone.Error, null, modifier = Modifier.size(18.dp)) },
            onClick = { if (!status.isLateLoadMode) navigator.push(Route.Install(preselectedKernelUri = null)) },
        )
    }
    if (BuildConfig.DEBUG) {
        WarningCard(
            message = stringResource(R.string.debug_version_notice),
            icon = { Icon(Icons.TwoTone.Error, null, modifier = Modifier.size(18.dp)) },
        )
    }
    if (!status.isOfficialSignature) {
        WarningCard(
            message = stringResource(R.string.unofficial_version_notice, stringResource(R.string.app_name)),
            icon = { Icon(Icons.TwoTone.Error, null, modifier = Modifier.size(18.dp)) },
        )
    }
    if (BuildConfig.IS_PR_BUILD || status.isPrBuild) {
        WarningCard(
            message = stringResource(R.string.home_pr_build_warning),
            icon = { Icon(Icons.TwoTone.Error, null, modifier = Modifier.size(18.dp)) },
        )
    }
    if (status.kernelPatchImplementation == KernelPatchImplementation.OFFICIAL) {
        WarningCard(
            message = stringResource(R.string.conflict_with_apatch),
            icon = { Icon(Icons.TwoTone.Error, null, modifier = Modifier.size(18.dp)) },
        )
    }
    if (status.ksuVersion != null && !status.isRootAvailable) {
        WarningCard(
            message = stringResource(R.string.grant_root_failed),
            icon = { Icon(Icons.TwoTone.Error, null, modifier = Modifier.size(18.dp)) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BentoTopBar(
    uiState: HomeUiState,
    onReboot: (String) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val navigator = LocalNavigator.current
    AppTopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        actions = {
            if (uiState.isCoreDataLoaded) {
                if (uiState.systemInfo.susfsVersionSupported && uiState.systemStatus.isFullFeatured) {
                    TopBarIconPill(onClick = { navigator.push(Route.SuSFSConfig) }) {
                        Icon(
                            imageVector = Icons.TwoTone.Tune,
                            contentDescription = stringResource(R.string.susfs_config_setting_title),
                        )
                    }
                }
                var showDropdown by remember { mutableStateOf(false) }
                KsuIsValid(uiState.systemStatus) {
                    if (uiState.systemStatus.isRootAvailable) {
                        TopBarIconPill(onClick = { showDropdown = true }) {
                            Icon(
                                imageVector = Icons.TwoTone.PowerSettingsNew,
                                contentDescription = stringResource(R.string.reboot),
                            )
                            DropdownMenuPopup(expanded = showDropdown, onDismissRequest = { showDropdown = false }) {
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
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun BentoHeroCard(
    uiState: HomeUiState,
    onClickInstall: () -> Unit,
) {
    val status = uiState.systemStatus
    val working = status.ksuVersion != null
    val accent = bentoAccent()
    val badgeText = when {
        status.isLateLoadMode -> stringResource(R.string.jailbreak_mode)
        status.isSafeMode -> stringResource(R.string.safe_mode)
        status.lkmMode == true -> "LKM"
        working -> stringResource(R.string.home_working)
        status.kernelVersion.isGKI() -> stringResource(R.string.home_not_installed)
        else -> stringResource(R.string.home_unsupported)
    }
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
    val subtitle = when {
        working -> stringResource(R.string.home_working)
        status.kernelVersion.isGKI() -> stringResource(R.string.home_click_to_install)
        else -> stringResource(R.string.home_unsupported_reason)
    }
    val metaLine = "SELinux: ${uiState.systemInfo.selinuxStatus.ifBlank { "Unknown" }}"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Bento.HeroMinHeight)
            .clip(Bento.CardShape)
            .clickable(enabled = !status.isLateLoadMode, onClick = onClickInstall),
    ) {
        Box(Modifier.matchParentSize().background(Bento.HeroBaseBrush))
        Box(Modifier.matchParentSize().background(Bento.HeroGlowTopBrush))
        Box(Modifier.matchParentSize().background(Bento.HeroGlowBottomBrush))
        Box(Modifier.matchParentSize().background(Bento.HeroScrimBrush))
        Box(Modifier.matchParentSize().border(0.75.dp, Bento.HeroBorderBrush, Bento.CardShape))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Bento.HeroMinHeight)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(Bento.AvatarShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.28f), Bento.AvatarShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(40.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Bento.BadgeBg.copy(alpha = 0.42f))
                        .border(0.5.dp, Bento.IceTint.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Bento.IceTint,
                        maxLines = 1,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = TextStyle(
                        brush = Bento.HeroTitleBrush,
                        fontSize = 27.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(Bento.BadgeBg.copy(alpha = 0.65f), Offset(0f, 2f), 10f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Bento.IceTint.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Bento.BadgeBg.copy(alpha = 0.56f))
                        .border(0.5.dp, Bento.IceTint.copy(alpha = 0.30f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = versionPill,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Text(
                    text = metaLine,
                    fontSize = 10.5.sp,
                    color = Bento.IceTint.copy(alpha = 0.90f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BentoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val (container, border) = bentoCardColors()
    Column(
        modifier = modifier
            .clip(Bento.CardShape)
            .background(container)
            .border(0.5.dp, border, Bento.CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        content = content,
    )
}

@Composable
private fun BentoStorageCard(
    used: Long,
    total: Long,
    modifier: Modifier = Modifier,
) {
    val accent = bentoAccent()
    val fraction = if (total > 0L) (used.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (fraction * 100f).toInt()
    BentoCard(modifier = modifier.heightIn(min = Bento.TileMinHeight)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Storage, null, tint = accent, modifier = Modifier.size(16.dp))
            Text("Storage", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(formatBytes(used), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("/ ${formatBytes(total)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction.coerceAtLeast(0.04f))
                        .clip(CircleShape)
                        .background(Bento.ProgressBrush),
                )
            }
        }
    }
}

@Composable
private fun BentoDeviceCard(
    deviceName: String,
    androidVersion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = bentoAccent()
    BentoCard(modifier = modifier.heightIn(min = Bento.TileMinHeight), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Android, null, tint = accent, modifier = Modifier.size(16.dp))
                Text("Device", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(deviceName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (androidVersion.isNotBlank()) {
                Text("Android $androidVersion", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BentoTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = bentoAccent()
    BentoCard(modifier = modifier.heightIn(min = Bento.TileMinHeight), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BentoMoreHardwareCard(onClick: () -> Unit) {
    val (container, border) = bentoCardColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Bento.CardShape)
            .background(container)
            .border(0.5.dp, border, Bento.CardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Android, null, tint = bentoAccent(), modifier = Modifier.size(18.dp))
            Column {
                Text("More hardware details", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Text("Processor, memory, battery, and display", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ManagerUpdateCard(update: ManagerUpdateInfo?) {
    val visibilityState = remember { MutableTransitionState(false) }
    var displayedUpdate by remember { mutableStateOf<ManagerUpdateInfo?>(null) }

    LaunchedEffect(update) {
        if (update != null) displayedUpdate = update
        visibilityState.targetState = update != null
    }

    AnimatedVisibility(
        visibleState = visibilityState,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        displayedUpdate?.let { ManagerUpdateCardContent(it) }
    }
}

@Composable
private fun ManagerUpdateCardContent(updateInfo: ManagerUpdateInfo) {
    val context = LocalContext.current
    val permissionRequestInterface = LocalPermissionRequestInterface.current
    val enqueueManagerUpdate = koinInject<EnqueueManagerUpdateUseCase>()
    val channelTitle = stringResource(
        if (updateInfo.channel == ManagerUpdateChannel.STABLE) {
            R.string.manager_update_stable
        } else {
            R.string.manager_update_beta
        },
    )
    val message = if (updateInfo.channel == ManagerUpdateChannel.STABLE) {
        stringResource(R.string.new_version_available, updateInfo.versionCode)
    } else {
        stringResource(R.string.beta_version_available, updateInfo.versionCode)
    }
    val details = stringResource(
        R.string.manager_update_details,
        updateInfo.versionName,
        updateInfo.versionCode,
        updateInfo.abi,
    )
    val dialogContent = if (updateInfo.changelog.isBlank()) details else "$details\n\n${updateInfo.changelog}"
    val updateText = stringResource(R.string.module_update)
    val updateDialog = rememberConfirmDialog(
        onConfirm = { downloadManagerUpdate(context, permissionRequestInterface, updateInfo, enqueueManagerUpdate) },
    )
    WarningCard(
        message = message,
        color = MaterialTheme.colorScheme.secondaryContainer,
        icon = { Icon(Icons.TwoTone.Info, null, modifier = Modifier.size(18.dp)) },
        onClick = {
            updateDialog.showConfirm(
                title = channelTitle,
                content = dialogContent,
                markdown = updateInfo.changelog.isNotBlank(),
                confirm = updateText,
            )
        },
    )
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
fun LearnMoreCard(showIcon: Boolean) {
    val uriHandler = LocalUriHandler.current
    val url = stringResource(R.string.home_learn_kernelsu_url)
    SegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.learn_more),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item {
            SettingsBaseWidget(
                icon = Icons.AutoMirrored.TwoTone.MenuBook.takeIf { showIcon },
                iconPlaceholder = false,
                title = stringResource(R.string.home_learn_kernelsu),
                description = stringResource(R.string.home_click_to_learn_kernelsu),
                onClick = { uriHandler.openUri(url) },
            )
        }
    }
}

@Composable
fun DonateCard(showIcon: Boolean) {
    val uriHandler = LocalUriHandler.current
    val supportUrl = stringResource(R.string.home_support_url)
    SegmentedColumn(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(R.string.home_support_title),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
    ) {
        item {
            SettingsBaseWidget(
                icon = Icons.TwoTone.VolunteerActivism.takeIf { showIcon },
                iconPlaceholder = false,
                title = stringResource(R.string.home_support_title),
                description = stringResource(R.string.home_support_content),
                onClick = { uriHandler.openUri(supportUrl) },
            )
        }
    }
}
