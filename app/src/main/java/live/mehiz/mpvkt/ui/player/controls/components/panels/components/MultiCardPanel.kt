package live.mehiz.mpvkt.ui.player.controls.components.panels.components

import android.content.res.Configuration.ORIENTATION_PORTRAIT
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MultiCardPanel(
  onDismissRequest: () -> Unit,
  @StringRes titleRes: Int,
  cardCount: Int,
  modifier: Modifier = Modifier,
  cards: @Composable (Int, Modifier) -> Unit,
) {
  BackHandler(onBack = onDismissRequest)
  val config = LocalConfiguration.current
  val orientation = config.orientation
  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val cardsContent = remember { movableContentOf { p1: Int, p2: Modifier -> cards(p1, p2) } }

  ConstraintLayout(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(safeInsets),
  ) {
    val settingsCards = createRef()

    val pagerState = rememberPagerState { cardCount }
    if (orientation == ORIENTATION_PORTRAIT) {
      Column(
        modifier = Modifier.constrainAs(settingsCards) {
          top.linkTo(parent.top, FogSpacing.Large)
          start.linkTo(parent.start)
          end.linkTo(parent.end)
        },
        verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
      ) {
        TopAppBar(
          title = {
            Text(
              text = stringResource(titleRes),
              style = MaterialTheme.typography.headlineMedium.copy(
                shadow = Shadow(color = FogColors.TitleShadow, blurRadius = 16f),
              ),
              color = FogColors.PlayerContent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          navigationIcon = {
            IconButton(onClick = onDismissRequest) {
              Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = null,
                tint = FogColors.PlayerContent,
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        HorizontalPager(
          state = pagerState,
          pageSize = PageSize.Fixed((config.screenWidthDp.dp * 0.9f).coerceAtMost(FogDimensions.PanelMaxWidth)),
          verticalAlignment = Alignment.Top,
          pageSpacing = MaterialTheme.spacing.smaller,
          contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
          beyondViewportPageCount = 1,
        ) { page ->
          cardsContent(page, Modifier.fillMaxWidth())
        }
      }
    } else {
      Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        modifier = Modifier
          .constrainAs(settingsCards) {
            top.linkTo(parent.top)
            end.linkTo(parent.end, FogSpacing.Large)
          }
          .padding(horizontal = FogSpacing.Small)
          .verticalScroll(rememberScrollState()),
      ) {
        Spacer(Modifier.height(FogSpacing.Large))
        Row(
          modifier = Modifier.width(FogDimensions.PanelMaxWidth),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineMedium.copy(
              shadow = Shadow(color = FogColors.TitleShadow, blurRadius = 16f),
            ),
            color = FogColors.PlayerContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismissRequest) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = null,
              tint = FogColors.PlayerContent,
            )
          }
        }
        repeat(cardCount) { cardsContent(it, Modifier) }
        Spacer(Modifier.height(FogSpacing.Large))
      }
    }
  }
}
