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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
  size: Dp = 26.dp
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
        .clip(RoundedCornerShape(6.dp))
        .border(1.dp, BorderSubtle, RoundedCornerShape(6.dp))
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
        .clip(RoundedCornerShape(6.dp))
        .background(EmeraldNeon.copy(alpha = 0.16f))
        .border(1.dp, BorderEmerald, RoundedCornerShape(6.dp))
    ) {
      Text(
        text = initials,
        color = EmeraldNeon,
        fontSize = 10.sp,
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
      style = MaterialTheme.typography.labelSmall,
      color = TextMuted,
      modifier = Modifier.padding(bottom = 4.dp)
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, BorderEmerald.copy(alpha = 0.45f)),
      color = Color.Black.copy(alpha = 0.6f),
      modifier = Modifier
        .fillMaxWidth()
        .height(96.dp)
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
fun DividerRowCard(text: String) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(EmeraldNeon.copy(alpha = 0.16f))
      .border(1.dp, BorderEmerald, RoundedCornerShape(8.dp))
      .padding(horizontal = 12.dp, vertical = 7.dp)
  ) {
    Text(
      text = text.uppercase(),
      style = MaterialTheme.typography.labelMedium,
      color = EmeraldNeon,
      fontWeight = FontWeight.ExtraBold
    )
  }
}

@Composable
fun MatchTipCard(tip: TipDto) {
  val status = (tip.status ?: "pending").lowercase()
  val (statusColor, statusLabel, statusIcon) = when (status) {
    "won" -> Triple(EmeraldNeon, "Won", Icons.Default.CheckCircle)
    "lost" -> Triple(LostRed, "Lost", Icons.Default.Cancel)
    else -> Triple(GoldAmber, "Pending", Icons.Default.HourglassBottom)
  }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color.Black.copy(alpha = 0.54f),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
      Column(modifier = Modifier.weight(1f)) {
        if (!tip.leagueTag.isNullOrBlank()) {
          Text(
            text = tip.leagueTag.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldNeon,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(2.dp))
        }
        Text(
          text = tip.matchTeams.orEmpty(),
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          fontWeight = FontWeight.Bold
        )
        if (!tip.pick.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = tip.pick,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        if (!tip.odds.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, BorderSubtle)
          ) {
            Text(
              text = tip.odds,
              style = MonoTabularStyle.copy(fontSize = 12.sp),
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = statusIcon,
            contentDescription = statusLabel,
            tint = statusColor,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor
          )
        }
      }
    }
  }
}

@Composable
fun InFeedPromoCard(onClaimClick: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = GoldPromo.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, GoldPromo.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("infeed_promo_card")
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
      Text(
        text = "Get 100% Deposit Bonus on ColdBet",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = GoldPromoText,
        modifier = Modifier
          .weight(1f)
          .padding(end = 8.dp)
      )
      Button(
        onClick = onClaimClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldPromo,
          contentColor = Color.Black
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("infeed_claim_bonus_button")
      ) {
        Text(
          text = "CLAIM BONUS",
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold
        )
      }
    }
  }
}

@Composable
fun SureCodeCard(
  item: SureCodeDto,
  resolvedLogo: BookmakerLogo?,
  onCopy: (String) -> Unit,
  onShare: (String, String?) -> Unit,
  onOpenLink: (String) -> Unit
) {
  val code = item.bookingCode.orEmpty()
  val bmName = item.bookmakerName.orEmpty()
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color.Black.copy(alpha = 0.54f),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(12.dp)
    ) {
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
            name = bmName,
            explicitUrl = item.logoUrl,
            resolvedLogo = resolvedLogo,
            size = 28.dp
          )
          Column {
            Text(
              text = "VERIFIED SLIP",
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldNeon
            )
            Text(
              text = bmName,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = item.slipType?.ifBlank { "Super Slip" } ?: "Super Slip",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          if (!item.odds.isNullOrBlank()) {
            Text(
              text = "Odds: ${item.odds}",
              style = MonoTabularStyle.copy(fontSize = 12.sp),
              color = GoldAmber
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Button(
          onClick = { onCopy(code) },
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = code,
            style = MonoTabularStyle.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = WhatsAppGreen,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { onShare(code, bmName) }
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
            Icon(
              Icons.Default.Share,
              contentDescription = stringResource(R.string.cd_share_code),
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        if (resolvedLogo != null && isSafeHttpUrl(resolvedLogo.linkUrl)) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, BorderEmerald),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clickable { onOpenLink(resolvedLogo.linkUrl!!) }
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
              Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = stringResource(R.string.cd_open_bookmaker),
                tint = EmeraldNeon,
                modifier = Modifier.size(18.dp)
              )
            }
          }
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
    shape = RoundedCornerShape(12.dp),
    color = ObsidianCardSolid.copy(alpha = 0.9f),
    border = BorderStroke(1.dp, BorderEmerald),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("booking_codes_box")
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(12.dp)
    ) {
      if (!mainCode.isNullOrBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            BookmakerLogoBadge(
              name = primaryBookmaker?.name ?: "ColdBet",
              explicitUrl = primaryBookmaker?.logoUrl,
              resolvedLogo = primaryBookmaker,
              size = 30.dp
            )
            Column {
              Text(
                text = (primaryBookmaker?.name?.let { "$it Booking Code" } ?: "Booking Code").uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
              )
              Text(
                text = mainCode,
                style = MonoTabularStyle.copy(fontSize = 15.sp),
                color = EmeraldNeon
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
              onClick = { onCopy(mainCode) },
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("copy_main_booking_code_button")
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            IconButton(
              onClick = { onShare(mainCode, primaryBookmaker?.name) },
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(WhatsAppGreen)
                .size(40.dp)
                .testTag("share_main_booking_code_button")
            ) {
              Icon(
                Icons.Default.Share,
                contentDescription = stringResource(R.string.cd_share_code),
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
            }

            if (primaryBookmaker != null && isSafeHttpUrl(primaryBookmaker.linkUrl)) {
              OutlinedButton(
                onClick = { onOpenLink(primaryBookmaker.linkUrl!!) },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, BorderEmerald),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Text("Open", color = EmeraldNeon, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      if (multiCodes.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          maxItemsInEachRow = 2,
          modifier = Modifier.fillMaxWidth()
        ) {
          multiCodes.forEach { entry ->
            val bm = resolveBookmaker(entry.company)
            val link = entry.linkUrl?.takeIf { isSafeHttpUrl(it) } ?: bm?.linkUrl
            val codeVal = entry.code.orEmpty()
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = ObsidianElevated,
              border = BorderStroke(1.dp, BorderSubtle),
              modifier = Modifier.weight(1f, fill = true)
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(8.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  BookmakerLogoBadge(
                    name = entry.company,
                    explicitUrl = entry.logoUrl,
                    resolvedLogo = bm,
                    size = 20.dp
                  )
                  Text(
                    text = entry.company.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  if (isSafeHttpUrl(link)) {
                    IconButton(
                      onClick = { onOpenLink(link!!) },
                      modifier = Modifier.size(24.dp)
                    ) {
                      Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = stringResource(R.string.cd_open_bookmaker),
                        tint = EmeraldNeon,
                        modifier = Modifier.size(14.dp)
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
                    style = MonoTabularStyle.copy(fontSize = 12.sp),
                    color = EmeraldNeon
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                      onClick = { onCopy(codeVal) },
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(BochaGreen)
                        .size(28.dp)
                    ) {
                      Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_code),
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                      )
                    }
                    IconButton(
                      onClick = { onShare(codeVal, entry.company) },
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(WhatsAppGreen)
                        .size(28.dp)
                    ) {
                      Icon(
                        Icons.Default.Share,
                        contentDescription = stringResource(R.string.cd_share_code),
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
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
    color = ObsidianSurface.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, BorderEmerald),
    tonalElevation = 8.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("sticky_promo_bar")
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = Icons.Default.CardGiftcard,
          contentDescription = null,
          tint = EmeraldNeon,
          modifier = Modifier.size(22.dp)
        )
        Column {
          Text(
            text = "Exclusive Signup Bonus",
            style = MaterialTheme.typography.labelLarge,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Button(
          onClick = onClaimClick,
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = BochaGreenBright,
            contentColor = Color.White
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("sticky_claim_now_button")
        ) {
          Text("CLAIM NOW", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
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
            tint = TextSecondary
          )
        }
      }
    }
  }
}

@Composable
fun GradientStadiumScrim(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.background(
      Brush.verticalGradient(
        colors = listOf(
          Color.Black.copy(alpha = 0.42f),
          Color.Black.copy(alpha = 0.25f),
          Color.Black.copy(alpha = 0.65f)
        )
      )
    )
  )
}
