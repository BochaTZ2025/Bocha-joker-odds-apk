package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BookingCodeEntry
import com.example.data.model.BookmakerLogo
import com.example.data.model.SponsoredBannerConfig
import com.example.data.model.SureCodeDto
import com.example.data.model.TipDto
import com.example.data.model.isSafeHttpUrl
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenBright
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldPromo
import com.example.ui.theme.GoldPromoText
import com.example.ui.theme.LostRed
import com.example.ui.theme.MonoTabularStyle
import com.example.ui.theme.ObsidianCardSolid
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen

val TableTextShadow = Shadow(
  color = Color.Black,
  offset = Offset(0f, 1.5f),
  blurRadius = 4f
)

fun copyToClipboard(context: Context, label: String, text: String, onDone: (Boolean) -> Unit) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  if (clipboard != null) {
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    onDone(true)
  } else {
    onDone(false)
  }
}

fun shareTextViaIntent(context: Context, text: String) {
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, text)
  }
  context.startActivity(Intent.createChooser(intent, "Share Booking Code"))
}

fun openExternalUrl(context: Context, url: String?) {
  if (!isSafeHttpUrl(url)) return
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url!!.trim()))
    context.startActivity(intent)
  }
}

@Composable
fun BookmakerLogoBadge(
  name: String?,
  explicitUrl: String?,
  resolvedLogo: BookmakerLogo?,
  size: Dp = 22.dp
) {
  val url = when {
    resolvedLogo != null && isSafeHttpUrl(resolvedLogo.logoUrl) -> resolvedLogo.logoUrl
    isSafeHttpUrl(explicitUrl) -> explicitUrl
    else -> null
  }
  var loadFailed by remember(url) { mutableStateOf(false) }

  if (url != null && !loadFailed) {
    AsyncImage(
      model = url,
      contentDescription = name ?: "Bookmaker logo",
      contentScale = ContentScale.Crop,
      onError = { loadFailed = true },
      modifier = Modifier
        .size(size)
        .clip(RoundedCornerShape(4.dp))
        .border(1.dp, BorderSubtle, RoundedCornerShape(4.dp))
    )
  } else {
    val initials = (name ?: "BK")
      .trim()
      .split(Regex("\\s+"))
      .mapNotNull { it.firstOrNull()?.uppercaseChar() }
      .take(2)
      .joinToString("")
      .ifBlank { "BK" }
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(size)
        .clip(RoundedCornerShape(4.dp))
        .background(EmeraldNeon.copy(alpha = 0.18f))
        .border(1.dp, BorderEmerald, RoundedCornerShape(4.dp))
    ) {
      Text(
        text = initials,
        color = EmeraldNeon,
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold
      )
    }
  }
}

@Composable
fun SponsoredBannerCard(
  banner: SponsoredBannerConfig,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (!banner.enabled || !isSafeHttpUrl(banner.imgUrl)) return
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("sponsored_banner_card")
  ) {
    Text(
      text = "SPONSORED PARTNER",
      style = MaterialTheme.typography.labelSmall.copy(shadow = TableTextShadow),
      color = TextSecondary,
      modifier = Modifier.padding(bottom = 2.dp)
    )
    Surface(
      shape = RoundedCornerShape(8.dp),
      border = BorderStroke(1.dp, BorderEmerald.copy(alpha = 0.45f)),
      color = Color.Black.copy(alpha = 0.28f),
      modifier = Modifier
        .fillMaxWidth()
        .height(72.dp)
        .clickable(onClick = onClick)
    ) {
      AsyncImage(
        model = banner.imgUrl,
        contentDescription = stringResource(R.string.cd_sponsored_banner),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

@Composable
fun TipsCompactTable(
  tips: List<TipDto>,
  showInFeedPromo: Boolean,
  onClaimPromoClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color.Black.copy(alpha = 0.34f),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tips_compact_table")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Table Header
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .background(BochaGreen.copy(alpha = 0.88f))
          .padding(horizontal = 6.dp, vertical = 6.dp)
      ) {
        TableHeaderCell("Match", Modifier.weight(0.38f), TextAlign.Start)
        TableHeaderCell("Pick", Modifier.weight(0.24f), TextAlign.Center)
        TableHeaderCell("Odds", Modifier.weight(0.14f), TextAlign.Center)
        TableHeaderCell("Status", Modifier.weight(0.24f), TextAlign.Center)
      }

      tips.forEachIndexed { idx, tip ->
        if (tip.isDivider == true) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxWidth()
              .background(EmeraldNeon.copy(alpha = 0.16f))
              .padding(horizontal = 8.dp, vertical = 5.dp)
          ) {
            Text(
              text = tip.dividerText.orEmpty().uppercase(),
              style = MaterialTheme.typography.labelSmall.copy(shadow = TableTextShadow),
              color = EmeraldNeon,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center
            )
          }
        } else {
          CompactMatchRow(tip)
        }
        if (idx < tips.lastIndex || showInFeedPromo) {
          HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
        }
      }

      if (showInFeedPromo) {
        InFeedPromoRow(onClaimClick = onClaimPromoClick)
      }
    }
  }
}

@Composable
private fun TableHeaderCell(
  text: String,
  modifier: Modifier = Modifier,
  align: TextAlign = TextAlign.Center
) {
  Text(
    text = text,
    style = TextStyle(
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = Color.White,
      shadow = TableTextShadow
    ),
    textAlign = align,
    maxLines = 1,
    modifier = modifier.padding(horizontal = 2.dp)
  )
}

@Composable
private fun CompactMatchRow(tip: TipDto) {
  val status = (tip.status ?: "pending").lowercase()
  val (statusColor, statusLabel, statusIcon) = when (status) {
    "won" -> Triple(EmeraldNeon, "Won", Icons.Default.CheckCircle)
    "lost" -> Triple(LostRed, "Lost", Icons.Default.Cancel)
    else -> Triple(GoldAmber, "Pending", Icons.Default.HourglassBottom)
  }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 6.dp, vertical = 5.dp)
  ) {
    Column(
      modifier = Modifier
        .weight(0.38f)
        .padding(end = 4.dp)
    ) {
      if (!tip.leagueTag.isNullOrBlank()) {
        Text(
          text = tip.leagueTag.uppercase(),
          style = TextStyle(
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = EmeraldNeon,
            shadow = TableTextShadow
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        text = tip.matchTeams.orEmpty(),
        style = TextStyle(
          fontSize = 10.5.sp,
          lineHeight = 12.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          shadow = TableTextShadow
        )
      )
    }

    Text(
      text = tip.pick.orEmpty(),
      style = TextStyle(
        fontSize = 10.5.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        shadow = TableTextShadow
      ),
      textAlign = TextAlign.Center,
      modifier = Modifier
        .weight(0.24f)
        .padding(horizontal = 2.dp)
    )

    Text(
      text = tip.odds.orEmpty(),
      style = MonoTabularStyle.copy(
        fontSize = 10.5.sp,
        color = Color.White,
        shadow = TableTextShadow
      ),
      textAlign = TextAlign.Center,
      maxLines = 1,
      modifier = Modifier
        .weight(0.14f)
        .padding(horizontal = 2.dp)
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier
        .weight(0.24f)
        .padding(start = 2.dp)
    ) {
      Icon(
        imageVector = statusIcon,
        contentDescription = statusLabel,
        tint = statusColor,
        modifier = Modifier.size(12.dp)
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = statusLabel,
        style = TextStyle(
          fontSize = 10.sp,
          fontWeight = FontWeight.ExtraBold,
          color = statusColor,
          shadow = TableTextShadow
        ),
        maxLines = 1
      )
    }
  }
}

@Composable
private fun InFeedPromoRow(onClaimClick: () -> Unit) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier
      .fillMaxWidth()
      .background(GoldPromo.copy(alpha = 0.14f))
      .padding(horizontal = 8.dp, vertical = 6.dp)
      .testTag("infeed_promo_card")
  ) {
    Text(
      text = "Get 100% Deposit Bonus on ColdBet",
      style = TextStyle(
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        color = GoldPromoText,
        shadow = TableTextShadow
      ),
      modifier = Modifier
        .weight(1f)
        .padding(end = 8.dp)
    )
    Surface(
      shape = RoundedCornerShape(6.dp),
      color = GoldPromo,
      onClick = onClaimClick,
      modifier = Modifier.testTag("infeed_claim_bonus_button")
    ) {
      Text(
        text = "CLAIM BONUS",
        color = Color.Black,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
      )
    }
  }
}

@Composable
fun SureCodesCompactTable(
  sureCodes: List<SureCodeDto>,
  resolveBookmaker: (String?) -> BookmakerLogo?,
  onCopy: (String) -> Unit,
  onShare: (String, String?) -> Unit,
  onOpenLink: (String) -> Unit
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color.Black.copy(alpha = 0.34f),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sure_codes_compact_table")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .background(BochaGreen.copy(alpha = 0.88f))
          .padding(horizontal = 6.dp, vertical = 6.dp)
      ) {
        TableHeaderCell("Bookmaker", Modifier.weight(0.34f), TextAlign.Start)
        TableHeaderCell("Slip Type", Modifier.weight(0.22f), TextAlign.Center)
        TableHeaderCell("Odds", Modifier.weight(0.12f), TextAlign.Center)
        TableHeaderCell("Code & Share", Modifier.weight(0.32f), TextAlign.Center)
      }

      sureCodes.forEachIndexed { idx, item ->
        val code = item.bookingCode.orEmpty()
        val bmName = item.bookmakerName.orEmpty()
        val resolvedLogo = resolveBookmaker(bmName)

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(0.34f)
          ) {
            BookmakerLogoBadge(
              name = bmName,
              explicitUrl = item.logoUrl,
              resolvedLogo = resolvedLogo,
              size = 20.dp
            )
            Column {
              Text(
                text = "VERIFIED SLIP",
                style = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold, color = EmeraldNeon, shadow = TableTextShadow),
                maxLines = 1
              )
              Text(
                text = bmName,
                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White, shadow = TableTextShadow),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Text(
            text = item.slipType?.ifBlank { "Super Slip" } ?: "Super Slip",
            style = TextStyle(fontSize = 10.sp, color = Color.White, shadow = TableTextShadow),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.22f)
          )

          Text(
            text = item.odds?.ifBlank { "-" } ?: "-",
            style = MonoTabularStyle.copy(fontSize = 10.5.sp, color = GoldAmber, shadow = TableTextShadow),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.12f)
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            modifier = Modifier.weight(0.32f)
          ) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = BochaGreen,
              onClick = { onCopy(code) }
            ) {
              Text(
                text = code,
                style = MonoTabularStyle.copy(fontSize = 9.5.sp, color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
              )
            }
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = WhatsAppGreen,
              onClick = { onShare(code, bmName) }
            ) {
              Icon(
                Icons.Default.Share,
                contentDescription = stringResource(R.string.cd_share_code),
                tint = Color.White,
                modifier = Modifier
                  .padding(4.dp)
                  .size(13.dp)
              )
            }
            if (resolvedLogo != null && isSafeHttpUrl(resolvedLogo.linkUrl)) {
              Surface(
                shape = RoundedCornerShape(5.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, BorderEmerald),
                onClick = { onOpenLink(resolvedLogo.linkUrl!!) }
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.OpenInNew,
                  contentDescription = stringResource(R.string.cd_open_bookmaker),
                  tint = EmeraldNeon,
                  modifier = Modifier
                    .padding(4.dp)
                    .size(13.dp)
                )
              }
            }
          }
        }

        if (idx < sureCodes.lastIndex) {
          HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.14f))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingCodesBox(
  mainCode: String?,
  primaryBookmaker: BookmakerLogo?,
  multiCodes: List<BookingCodeEntry>,
  resolveBookmaker: (String?) -> BookmakerLogo?,
  onCopy: (String) -> Unit,
  onShare: (String, String?) -> Unit,
  onOpenLink: (String) -> Unit
) {
  if (mainCode.isNullOrBlank() && multiCodes.isEmpty()) return

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = ObsidianCardSolid.copy(alpha = 0.56f),
    border = BorderStroke(1.dp, BorderEmerald),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("booking_codes_box")
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
      if (!mainCode.isNullOrBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            BookmakerLogoBadge(
              name = primaryBookmaker?.name ?: "ColdBet",
              explicitUrl = primaryBookmaker?.logoUrl,
              resolvedLogo = primaryBookmaker,
              size = 26.dp
            )
            Column {
              Text(
                text = (primaryBookmaker?.name?.let { "$it Booking Code" } ?: "Booking Code").uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
              )
              Text(
                text = mainCode,
                style = MonoTabularStyle.copy(fontSize = 13.5.sp, shadow = TableTextShadow),
                color = EmeraldNeon
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = BochaGreen,
              onClick = { onCopy(mainCode) },
              modifier = Modifier.testTag("copy_main_booking_code_button")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }

            Surface(
              shape = RoundedCornerShape(6.dp),
              color = WhatsAppGreen,
              onClick = { onShare(mainCode, primaryBookmaker?.name) },
              modifier = Modifier.testTag("share_main_booking_code_button")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
              ) {
                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.cd_share_code), tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }

            if (primaryBookmaker != null && isSafeHttpUrl(primaryBookmaker.linkUrl)) {
              OutlinedButton(
                onClick = { onOpenLink(primaryBookmaker.linkUrl!!) },
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, BorderEmerald),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text("Open", color = EmeraldNeon, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      if (multiCodes.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          maxItemsInEachRow = 2,
          modifier = Modifier.fillMaxWidth()
        ) {
          multiCodes.forEach { entry ->
            val bm = resolveBookmaker(entry.company)
            val link = entry.linkUrl?.takeIf { isSafeHttpUrl(it) } ?: bm?.linkUrl
            val codeVal = entry.code.orEmpty()
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = ObsidianElevated.copy(alpha = 0.72f),
              border = BorderStroke(1.dp, BorderSubtle),
              modifier = Modifier.weight(1f, fill = true)
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(6.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  BookmakerLogoBadge(
                    name = entry.company,
                    explicitUrl = entry.logoUrl,
                    resolvedLogo = bm,
                    size = 18.dp
                  )
                  Text(
                    text = entry.company.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  if (isSafeHttpUrl(link)) {
                    IconButton(
                      onClick = { onOpenLink(link!!) },
                      modifier = Modifier.size(20.dp)
                    ) {
                      Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = stringResource(R.string.cd_open_bookmaker),
                        tint = EmeraldNeon,
                        modifier = Modifier.size(12.dp)
                      )
                    }
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = codeVal,
                    style = MonoTabularStyle.copy(fontSize = 11.sp),
                    color = EmeraldNeon
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                      onClick = { onCopy(codeVal) },
                      modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(BochaGreen)
                        .size(24.dp)
                    ) {
                      Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_code),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                      )
                    }
                    IconButton(
                      onClick = { onShare(codeVal, entry.company) },
                      modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(WhatsAppGreen)
                        .size(24.dp)
                    ) {
                      Icon(
                        Icons.Default.Share,
                        contentDescription = stringResource(R.string.cd_share_code),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                      )
                    }
                  }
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
fun StickyPromoBar(
  onClaimClick: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = ObsidianSurface.copy(alpha = 0.86f),
    border = BorderStroke(1.dp, BorderEmerald),
    tonalElevation = 6.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticky_promo_bar")
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = Icons.Default.CardGiftcard,
          contentDescription = null,
          tint = EmeraldNeon,
          modifier = Modifier.size(18.dp)
        )
        Column {
          Text(
            text = "Exclusive Signup Bonus",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
          )
          Text(
            text = "Promo Code: BOCHA",
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldNeon
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Button(
          onClick = onClaimClick,
          shape = RoundedCornerShape(7.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = BochaGreenBright,
            contentColor = Color.White
          ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .height(36.dp)
            .testTag("sticky_claim_now_button")
        ) {
          Text("CLAIM NOW", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("dismiss_promo_button")
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.cd_dismiss_promo),
            tint = TextSecondary,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }
}

@Composable
fun GradientStadiumScrim(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.background(Color.Black.copy(alpha = 0.13f))
  )
}
