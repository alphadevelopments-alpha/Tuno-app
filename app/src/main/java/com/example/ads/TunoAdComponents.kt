package com.example.ads

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.SongEntity
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedGlassSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import com.startapp.sdk.ads.nativead.NativeAdDetails

/**
 * High-fill Start.io Standard Banner wrapped cleanly in Tuno's dark-glass surface.
 * Skips WebView creation completely on emulators or before SDK initialization completes.
 * Remains visually unobtrusive until Start.io delivers an ad via [BannerListener.onReceiveAd].
 */
@Composable
fun TunoBannerAdSlot(
    isSdkReady: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isSdkReady || TunoAdManager.isEmulator) return

    var isBannerLoaded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isBannerLoaded) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    DeepIndigoSurface.copy(alpha = 0.92f),
                                    ElevatedGlassSurface.copy(alpha = 0.84f)
                                )
                            )
                        )
                        .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                        .padding(vertical = 8.dp, horizontal = 8.dp)
                } else {
                    Modifier
                }
            )
            .testTag("home_banner_ad_slot"),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            factory = { context ->
                val density = context.resources.displayMetrics.density
                val bannerWidthPx = (320 * density).toInt()
                val bannerHeightPx = (50 * density).toInt()

                val container = FrameLayout(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                val banner = Banner(
                    context,
                    object : BannerListener {
                        override fun onReceiveAd(bannerView: View) {
                            isBannerLoaded = true
                            TunoAdManager.reportBannerStatus("Loaded")
                        }

                        override fun onFailedToReceiveAd(bannerView: View) {
                            isBannerLoaded = false
                            TunoAdManager.reportBannerStatus("Unfilled (NO FILL)")
                        }

                        override fun onImpression(bannerView: View) {
                            TunoAdManager.reportBannerStatus("Loaded · Impression Recorded")
                        }

                        override fun onClick(bannerView: View) {
                            // Click handled by Start.io SDK
                        }
                    }
                )
                val bannerParams = FrameLayout.LayoutParams(
                    bannerWidthPx,
                    bannerHeightPx,
                    Gravity.CENTER
                )
                container.addView(banner, bannerParams)
                TunoAdManager.reportBannerStatus("Requesting Banner…")
                banner.loadAd(320, 50)
                container
            }
        )
    }
}

/**
 * Policy-compliant dark-glass Start.io Native Ad card styled to harmonize
 * cleanly with Tuno's Obsidian & Electric Cyan Home feed.
 * Registers the underlying Android container with Start.io's SDK for accurate
 * impression and click tracking. Renders nothing when [nativeAd] is null.
 */
@Composable
fun TunoNativeAdCard(
    nativeAd: NativeAdDetails?,
    modifier: Modifier = Modifier
) {
    if (nativeAd == null) return

    val adBadgeText = stringResource(R.string.ad_badge_label)
    val sponsoredLabel = stringResource(R.string.ad_sponsored_label)
    val defaultCtaText = stringResource(R.string.ad_default_cta)

    val pureColor = TextPure.toArgb()
    val secondaryColor = TextSecondary.toArgb()
    val mutedColor = TextMuted.toArgb()
    val cyanColor = ElectricCyan.toArgb()
    val obsidianColor = ObsidianVoid.toArgb()
    val goldColor = CinemaGold.toArgb()
    val iconSurfaceColor = ElevatedGlassSurface.toArgb()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        DeepIndigoSurface.copy(alpha = 0.94f),
                        ElevatedGlassSurface.copy(alpha = 0.86f)
                    )
                )
            )
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .testTag("home_native_ad_card")
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            factory = { context ->
                val density = context.resources.displayMetrics.density
                fun dp(value: Int): Int = (value * density).toInt()

                val rootColumn = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }

                // Top Row: Clear "Ad" badge + "Sponsored"
                val headerRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }

                val badgeView = TextView(context).apply {
                    text = adBadgeText
                    setTextColor(obsidianColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    background = GradientDrawable().apply {
                        setColor(goldColor)
                        cornerRadius = dp(6).toFloat()
                    }
                }

                val advertiserView = TextView(context).apply {
                    text = sponsoredLabel
                    setTextColor(mutedColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        marginStart = dp(8)
                    }
                }

                headerRow.addView(badgeView)
                headerRow.addView(advertiserView)

                // Content Row: Artwork Icon + Title + Description
                val contentRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(10)
                    }
                }

                val iconView = ImageView(context).apply {
                    id = View.generateViewId()
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    clipToOutline = true
                    background = GradientDrawable().apply {
                        setColor(iconSurfaceColor)
                        cornerRadius = dp(12).toFloat()
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)).apply {
                        marginEnd = dp(12)
                    }
                }

                val textColumn = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                }

                val headlineView = TextView(context).apply {
                    setTextColor(pureColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setTypeface(typeface, Typeface.BOLD)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }

                val bodyView = TextView(context).apply {
                    setTextColor(secondaryColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(3)
                    }
                }

                textColumn.addView(headlineView)
                textColumn.addView(bodyView)
                contentRow.addView(iconView)
                contentRow.addView(textColumn)

                // CTA Button (48dp touch height, Electric Cyan pill)
                val ctaButton = Button(context).apply {
                    isAllCaps = false
                    isClickable = false
                    isFocusable = false
                    setTextColor(obsidianColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTypeface(typeface, Typeface.BOLD)
                    minHeight = dp(48)
                    minimumHeight = dp(48)
                    setPadding(dp(18), dp(8), dp(18), dp(8))
                    background = GradientDrawable().apply {
                        setColor(cyanColor)
                        cornerRadius = dp(14).toFloat()
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(12)
                    }
                }

                rootColumn.addView(headerRow)
                rootColumn.addView(contentRow)
                rootColumn.addView(ctaButton)
                rootColumn.tag = NativeAdViewHolder(
                    iconView = iconView,
                    headlineView = headlineView,
                    bodyView = bodyView,
                    ctaButton = ctaButton
                )
                rootColumn
            },
            update = { rootView ->
                val holder = rootView.tag as? NativeAdViewHolder ?: return@AndroidView
                if (holder.boundAd === nativeAd) return@AndroidView
                holder.boundAd = nativeAd

                holder.headlineView.text = nativeAd.title.orEmpty()

                val desc = nativeAd.description.orEmpty()
                if (desc.isBlank()) {
                    holder.bodyView.visibility = View.GONE
                } else {
                    holder.bodyView.visibility = View.VISIBLE
                    holder.bodyView.text = desc
                }

                val bitmap = nativeAd.imageBitmap ?: nativeAd.secondaryImageBitmap
                if (bitmap != null) {
                    holder.iconView.visibility = View.VISIBLE
                    holder.iconView.setImageBitmap(bitmap)
                } else {
                    holder.iconView.visibility = View.GONE
                }

                val ctaLabel = nativeAd.callToAction?.takeIf { it.isNotBlank() } ?: defaultCtaText
                holder.ctaButton.text = ctaLabel

                nativeAd.registerViewForInteraction(rootView)
                rootView.requestLayout()
            }
        )
    }
}

private class NativeAdViewHolder(
    val iconView: ImageView,
    val headlineView: TextView,
    val bodyView: TextView,
    val ctaButton: Button,
    var boundAd: NativeAdDetails? = null
)

/**
 * Confirmation dialog shown before triggering a Start.io Rewarded Video Ad for offline song downloads.
 */
@Composable
fun RewardedDownloadDialog(
    song: SongEntity,
    isRewardedAdReady: Boolean,
    isRewardedAdLoading: Boolean,
    onConfirmWatchAndDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepIndigoSurface,
        titleContentColor = TextPure,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
            .testTag("rewarded_download_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                ElectricCyan.copy(alpha = 0.22f),
                                NeonViolet.copy(alpha = 0.26f)
                            )
                        )
                    )
                    .border(1.dp, ElectricCyan.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DownloadForOffline,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.rewarded_download_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPure
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isRewardedAdReady || isRewardedAdLoading) {
                        stringResource(R.string.rewarded_download_message, song.songTitle)
                    } else {
                        stringResource(R.string.rewarded_download_message_no_ad, song.songTitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (song.singerName.isNotBlank() || song.movieTitle.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedGlassSurface.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.songTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPure,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(song.singerName, song.movieTitle)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            M3Button(
                onClick = onConfirmWatchAndDownload,
                enabled = !isRewardedAdLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianVoid,
                    disabledContainerColor = ElectricCyan.copy(alpha = 0.45f),
                    disabledContentColor = ObsidianVoid
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_rewarded_download_button")
            ) {
                if (isRewardedAdLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = ObsidianVoid
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (isRewardedAdReady) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = stringResource(
                        when {
                            isRewardedAdLoading -> R.string.rewarded_download_cta_loading
                            isRewardedAdReady -> R.string.rewarded_download_cta
                            else -> R.string.rewarded_download_cta_direct
                        }
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_rewarded_download_button")
            ) {
                Text(
                    text = stringResource(R.string.rewarded_download_cancel),
                    color = TextSecondary
                )
            }
        }
    )
}
