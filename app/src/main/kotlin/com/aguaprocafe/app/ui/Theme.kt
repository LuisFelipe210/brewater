@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.aguaprocafe.app.ui

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.aguaprocafe.app.domain.Status
import com.aguaprocafe.app.domain.Verdict

/*
 * Identidade fixa do DESIGN.md: espresso, crema, cobre só para ação, teal só para a zona ideal da
 * SCA. As cores do papel de parede (Material You) não entram mais: a marca manda.
 */

/** Tokens do DESIGN.md que não cabem num ColorScheme. */
object Brand {
    val espresso = Color(0xFF1E120C)
    val crema = Color(0xFFE9B98F)
    val onEspresso = Color(0xFFF3F5F2)
    val zone = Color(0xFF2BB3BD)
    val zoneDeep = Color(0xFF0B7A83)
    val zoneLabel = Color(0xFFA6EDF1)
    val copper = Color(0xFFB85F27)
    val copperDark = Color(0xFFE39A62)
}

private val Light = lightColorScheme(
    primary = Brand.copper,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF4DFD0),
    onPrimaryContainer = Color(0xFF5A2808),
    secondary = Color(0xFF6A5A50),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1E0D4), // botão tonal: cobre a ~15%
    onSecondaryContainer = Color(0xFF8A3F12),
    tertiary = Brand.zoneDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDEFF1),
    onTertiaryContainer = Color(0xFF05393D),
    error = Color(0xFFB03A22),
    onError = Color.White,
    errorContainer = Color(0xFFFBDDD6),
    onErrorContainer = Color(0xFF5E1608),
    background = Color(0xFFF3F5F2),
    onBackground = Brand.espresso,
    surface = Color(0xFFF3F5F2),
    onSurface = Brand.espresso,
    surfaceVariant = Color(0xFFE6E8E3),
    onSurfaceVariant = Color(0xFF5A4D45),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE2E5E0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8F6),
    surfaceContainer = Color(0xFFEFF1ED),
    surfaceContainerHigh = Color(0xFFE9ECE7),
    surfaceContainerHighest = Color(0xFFE2E5E0),
    outline = Color(0xFF7A6C63),
    outlineVariant = Color(0xFFD6D3CD),
)

private val Dark = darkColorScheme(
    primary = Brand.copperDark,
    onPrimary = Color(0xFF3A1A06),
    primaryContainer = Color(0xFF5C2D10),
    onPrimaryContainer = Color(0xFFFAD9BF),
    secondary = Color(0xFFD2BFB1),
    onSecondary = Color(0xFF382A20),
    secondaryContainer = Color(0xFF3A2618),
    onSecondaryContainer = Color(0xFFF2BC90),
    tertiary = Brand.zone,
    onTertiary = Color(0xFF00363A),
    tertiaryContainer = Color(0xFF0B4A50),
    onTertiaryContainer = Brand.zoneLabel,
    error = Color(0xFFFF8A72),
    onError = Color(0xFF4A1004),
    errorContainer = Color(0xFF6A2112),
    onErrorContainer = Color(0xFFFFDAD2),
    background = Color(0xFF0B0907),
    onBackground = Color(0xFFF3F0EC),
    surface = Color(0xFF0B0907),
    onSurface = Color(0xFFF3F0EC),
    surfaceVariant = Color(0xFF2A221D),
    onSurfaceVariant = Color(0xFFBDB5AD),
    surfaceBright = Color(0xFF2A221D),
    surfaceDim = Color(0xFF0B0907),
    surfaceContainerLowest = Color(0xFF0B0907),
    surfaceContainerLow = Color(0xFF130F0C),
    surfaceContainer = Color(0xFF1A1512), // card-dark
    surfaceContainerHigh = Color(0xFF241D19),
    surfaceContainerHighest = Color(0xFF2F2723),
    outline = Color(0xFF8E847B),
    outlineVariant = Color(0xFF3A312B),
)

@Immutable
data class StatusColors(
    val ideal: Color,
    val atencao: Color,
    val ruim: Color,
    val neutro: Color,
    val boa: Color = ideal,
) {
    fun of(s: Status) = when (s) {
        Status.IDEAL -> ideal
        Status.BAIXO, Status.ALTO -> atencao
        Status.MUITO_BAIXO, Status.MUITO_ALTO -> ruim
    }

    fun of(v: Verdict) = when (v) {
        Verdict.EXCELENTE -> ideal
        Verdict.BOA -> boa
        Verdict.REGULAR -> atencao
        Verdict.RUIM -> ruim
        Verdict.INSUFICIENTE -> neutro
    }
}

// "Tintas" de status (DESIGN.md: ok / warn / bad / boa-text), para texto sobre papel
private val LightStatus = StatusColors(
    ideal = Color(0xFF1F7A45),
    atencao = Color(0xFF8A5A00),
    ruim = Color(0xFFB03A22),
    neutro = Color(0xFF6B625C),
    boa = Color(0xFF4C7410),
)
private val DarkStatus = StatusColors(
    ideal = Color(0xFF5FD892),
    atencao = Color(0xFFF5C45E),
    ruim = Color(0xFFFF8A72),
    neutro = Color(0xFFA09890),
    boa = Color(0xFFB8E070),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

/** Teal da zona ideal: o profundo sobre papel claro, o vivo no escuro. Só para o que é "ideal SCA". */
val LocalZoneColor = staticCompositionLocalOf { Brand.zoneDeep }

/**
 * Fundo da tela e dos cartões (DESIGN.md: ground / card). No claro, cartão branco sobre papel
 * mineral; no escuro, cartão quente sobre quase preto.
 */
@Immutable
data class Superficies(val tela: Color, val item: Color) {
    companion object {
        fun de(c: ColorScheme, dark: Boolean) =
            if (dark) Superficies(tela = c.surfaceContainerLowest, item = c.surfaceContainer)
            else Superficies(tela = c.background, item = c.surfaceContainerLowest)
    }
}

val LocalSuperficies = staticCompositionLocalOf { Superficies(Color.Unspecified, Color.Unspecified) }

@Composable
fun itemColors(): ListItemColors = ListItemDefaults.segmentedColors(containerColor = LocalSuperficies.current.item)

// --- tipografia: números pesados, arredondados e tabulares ---

/** Família arredondada do sistema; se o aparelho não tiver, cai na sans padrão com o mesmo peso. */
val Arredondada: FontFamily = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-rounded"), FontWeight.ExtraBold),
    Font(DeviceFontFamilyName("sans-serif-rounded"), FontWeight.Bold),
    Font(DeviceFontFamilyName("sans-serif-rounded"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif"), FontWeight.ExtraBold),
    Font(DeviceFontFamilyName("sans-serif"), FontWeight.Bold),
    Font(DeviceFontFamilyName("sans-serif"), FontWeight.Normal),
)

/** Algarismos de largura fixa: colunas de números não tremem enquanto contam. */
const val TABULAR = "tnum"

/** Nota grande (veredito) e valores: arredondado, 800, tabular. */
fun numeroPesado(tamanho: TextUnit, peso: FontWeight = FontWeight.ExtraBold) = TextStyle(
    fontFamily = Arredondada,
    fontWeight = peso,
    fontSize = tamanho,
    lineHeight = tamanho * 1.05f,
    letterSpacing = (-0.03f * tamanho.value).sp,
    fontFeatureSettings = TABULAR,
)

/** Complementa um estilo do Material com números tabulares (para qualquer texto que mostre números). */
fun TextStyle.tabular() = copy(fontFeatureSettings = TABULAR)

/** Estilo de título do DESIGN.md (arredondado 800) sobre o estilo do Material. */
fun TextStyle.titulo() = copy(fontFamily = Arredondada, fontWeight = FontWeight.ExtraBold)

/**
 * Movimento reduzido: "Remover animações" do Android (escala de animação = 0). As animações do
 * Compose já pulam para o fim sozinhas nesse caso; isto cobre o que o Compose não escala
 * (atrasos do escalonamento, transições de tela, laços infinitos).
 */
val LocalMovimentoReduzido = staticCompositionLocalOf { false }

@Composable
private fun rememberMovimentoReduzido(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Material 3 Expressive com a paleta fixa da marca (claro e escuro pelo sistema). Sem cores
 * dinâmicas: o espresso, o cobre e o teal são o que identifica o app.
 */
@Composable
fun BrewaterTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) Dark else Light
    CompositionLocalProvider(
        LocalStatusColors provides if (dark) DarkStatus else LightStatus,
        LocalSuperficies provides Superficies.de(scheme, dark),
        LocalZoneColor provides if (dark) Brand.zone else Brand.zoneDeep,
        LocalMovimentoReduzido provides rememberMovimentoReduzido(),
    ) {
        MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
    }
}
