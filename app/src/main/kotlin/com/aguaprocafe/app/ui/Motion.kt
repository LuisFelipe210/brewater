@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.aguaprocafe.app.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/*
 * Vocabulário de movimento do Android. Tudo que se mexe passa por aqui para obedecer a um só
 * lugar quando o sistema pede movimento reduzido (LocalMovimentoReduzido).
 *
 *  - Espaço (posição, escala, tamanho): molas do MotionScheme expressive (defaultSpatialSpec).
 *  - Efeito (opacidade, cor): molas sem quique do MotionScheme (defaultEffectsSpec).
 *  - Números e a rota: tween com ease-out-quart, o mesmo curso do iPhone.
 */

/** ease-out-quart do DESIGN.md: arranque rápido, chegada longa e macia. */
val EaseOutQuart = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

/** Passo entre itens do escalonamento e teto do atraso total (nada espera mais que ~1 s). */
const val PASSO_ESCALONADO_MS = 65
const val TETO_ESCALONADO_MS = 900

/** Atraso do item de ordem [ordem] no escalonamento, com teto. */
fun atrasoDaOrdem(ordem: Int, passo: Int = PASSO_ESCALONADO_MS) = (ordem * passo).coerceAtMost(TETO_ESCALONADO_MS)

/**
 * Memória de uma entrada escalonada. Cada chave anima uma única vez por estado: itens que saem da
 * tela e voltam (LazyColumn) não repetem a entrada, e itens que só aparecem ao rolar entram na
 * hora, sem herdar o atraso de quem foi montado no começo.
 */
class EntradaState {
    internal val vistos = HashSet<Any>()
    internal var inicio = SystemClock.uptimeMillis()

    /** Para estados que vivem mais que a tela: recomeça a contagem do atraso na primeira exibição. */
    fun iniciarSeVazio() {
        if (vistos.isEmpty()) inicio = SystemClock.uptimeMillis()
    }
}

/** Lista da Home: anima uma vez por abertura do app, e só o que é novo depois disso. */
val EntradaHome = EntradaState()

/**
 * Entrada: sobe [deslocamento] com mola expressiva e aparece, depois de [atrasoMs] contados desde o
 * início da tela. Com movimento reduzido já nasce no lugar.
 */
fun Modifier.escalonado(
    estado: EntradaState,
    chave: Any,
    atrasoMs: Int = 0,
    deslocamento: Dp = 20.dp,
): Modifier = composed {
    val reduzido = LocalMovimentoReduzido.current
    val jaVisto = remember(chave) { reduzido || chave in estado.vistos }
    val p = remember(chave) { Animatable(if (jaVisto) 1f else 0f) }
    val mola = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(chave) {
        estado.vistos += chave
        if (jaVisto) return@LaunchedEffect
        val falta = atrasoMs - (SystemClock.uptimeMillis() - estado.inicio)
        if (falta > 0) delay(falta)
        p.animateTo(1f, mola)
    }
    graphicsLayer {
        val v = p.value
        alpha = (v * 1.5f).coerceIn(0f, 1f)
        translationY = (1f - v) * deslocamento.toPx()
    }
}

/**
 * Feedback de toque: o item afunda um pouco ao ser pressionado e volta com mola. Não consome
 * eventos (o clique, a rolagem e o ripple seguem funcionando) e solta se o gesto virar rolagem.
 */
fun Modifier.pressScale(escala: Float = 0.97f): Modifier = composed {
    val reduzido = LocalMovimentoReduzido.current
    var pressionado by remember { mutableStateOf(false) }
    val s by animateFloatAsState(
        targetValue = if (pressionado && !reduzido) escala else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press",
    )
    this
        .graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressionado = true
                waitForUpOrCancellation(PointerEventPass.Initial)
                pressionado = false
            }
        }
}

/** Ordem de ease-out-back para quiques curtos desenhados à mão (pontos do gráfico). */
fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = t.coerceIn(0f, 1f) - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}
