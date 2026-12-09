package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.LocalAppStrings
import com.example.domain.model.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
  hasCompletedOnboarding: Boolean,
  onNavigateNext: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val scale = remember { Animatable(0.84f) }
  val alpha = remember { Animatable(0f) }

  LaunchedEffect(hasCompletedOnboarding) {
    launch { scale.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
    launch { alpha.animateTo(1f, tween(450)) }
    delay(850)
    onNavigateNext(if (hasCompletedOnboarding) "dashboard" else "onboarding")
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
              MaterialTheme.colorScheme.background,
            )
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.padding(32.dp)
          .scale(scale.value)
          .alpha(alpha.value),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        tonalElevation = 6.dp,
        modifier = Modifier.size(92.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.ic_controller_foreground_1796822991078),
          contentDescription = strings.appTitle,
          contentScale = ContentScale.Crop,
        )
      }
      Text(
        text = strings.appTitle,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = strings.splashSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun OnboardingScreen(
  currentLanguage: AppLanguage,
  onLanguageChange: (AppLanguage) -> Unit,
  onFinish: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val pages =
    listOf(
      strings.onboardingTitle1 to strings.onboardingDesc1,
      strings.onboardingTitle2 to strings.onboardingDesc2,
      strings.onboardingTitle3 to strings.onboardingDesc3,
    )
  val pagerState = rememberPagerState(pageCount = { pages.size })
  val scope = rememberCoroutineScope()

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = currentLanguage == AppLanguage.ENGLISH,
          onClick = { onLanguageChange(AppLanguage.ENGLISH) },
          label = { Text("EN") },
          leadingIcon = {
            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("onboarding_lang_en"),
        )
        FilterChip(
          selected = currentLanguage == AppLanguage.ARABIC,
          onClick = { onLanguageChange(AppLanguage.ARABIC) },
          label = { Text("العربية") },
          modifier = Modifier.testTag("onboarding_lang_ar"),
        )
      }
      TextButton(onClick = onFinish, modifier = Modifier.testTag("onboarding_skip_btn")) {
        Text(strings.onboardingSkip)
      }
    }

    Spacer(Modifier.height(12.dp))

    Image(
      painter = painterResource(R.drawable.img_onboarding_controller_1796822991529),
      contentDescription = strings.appTitle,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 540.dp)
          .height(220.dp)
          .clip(RoundedCornerShape(22.dp)),
    )

    HorizontalPager(
      state = pagerState,
      modifier = Modifier.weight(1f).widthIn(max = 600.dp),
    ) { page ->
      val (title, desc) = pages[page]
      Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 24.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Hub,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = desc,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(pages.size) { index ->
        val active = pagerState.currentPage == index
        Box(
          modifier =
            Modifier.size(width = if (active) 24.dp else 8.dp, height = 8.dp)
              .clip(CircleShape)
              .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
              )
        )
      }
    }

    Spacer(Modifier.height(20.dp))

    Button(
      onClick = {
        if (pagerState.currentPage < pages.lastIndex) {
          scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        } else {
          onFinish()
        }
      },
      modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).height(52.dp).testTag("onboarding_next_btn"),
    ) {
      Text(
        if (pagerState.currentPage == pages.lastIndex) strings.onboardingGetStarted
        else strings.onboardingNext
      )
    }
  }
}
