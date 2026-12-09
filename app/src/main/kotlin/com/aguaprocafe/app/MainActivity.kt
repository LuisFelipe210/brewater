package com.aguaprocafe.app

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.aguaprocafe.app.ui.LocalMovimentoReduzido
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aguaprocafe.app.ui.BrewaterTheme
import com.aguaprocafe.app.ui.AppViewModel
import com.aguaprocafe.app.ui.EditScreen
import com.aguaprocafe.app.ui.HomeScreen
import com.aguaprocafe.app.ui.ResultScreen
import com.aguaprocafe.app.ui.Screen
import com.aguaprocafe.app.update.UpdateDialog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BrewaterTheme {
                App()
                UpdateDialog()
            }
        }
    }
}

@Composable
private fun App(vm: AppViewModel = viewModel()) {
    val context = LocalContext.current
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { vm.onCameraResult(it) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onGalleryResult(uri)
    }

    val openCamera = {
        val file = vm.preparePhotoFile()
        try {
            camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.files", file))
        } catch (e: ActivityNotFoundException) {
            vm.cancelPendingPhoto()
            Toast.makeText(context, "Nenhum app de câmera encontrado", Toast.LENGTH_SHORT).show()
        }
    }
    val openGallery = {
        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    BackHandler(enabled = vm.stack.size > 1) { vm.back() }

    // Transições com as molas do Material Expressive (posição/escala: spatial; opacidade: effects):
    //  - Home → Resultado: a tela nova "cresce" do centro (escala 0,92 → 1) e a antiga recua um pouco;
    //    voltar faz o caminho inverso, com o Resultado encolhendo por cima da Home.
    //  - Para Editar: sobe como folha, de baixo; ao sair (salvar/voltar) desce por cima, revelando
    //    a tela de trás, que já estava no lugar.
    // Com movimento reduzido do sistema, a troca é seca (sem animar).
    val motion = MaterialTheme.motionScheme
    val reduzido = LocalMovimentoReduzido.current
    AnimatedContent(
        targetState = vm.stack,
        transitionSpec = {
            if (reduzido) return@AnimatedContent EnterTransition.None togetherWith ExitTransition.None
            val de = initialState.last()
            val para = targetState.last()
            val avancando = targetState.size > initialState.size
            when {
                para is Screen.Edit ->
                    (slideInVertically(motion.defaultSpatialSpec()) { h -> h / 6 } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                        (scaleOut(motion.defaultSpatialSpec(), targetScale = 0.96f) + fadeOut(motion.fastEffectsSpec()))
                de is Screen.Edit ->
                    (scaleIn(motion.defaultSpatialSpec(), initialScale = 0.96f) + fadeIn(motion.defaultEffectsSpec())) togetherWith
                        (slideOutVertically(motion.defaultSpatialSpec()) { h -> h / 6 } + fadeOut(motion.fastEffectsSpec()))
                avancando ->
                    (scaleIn(motion.defaultSpatialSpec(), initialScale = 0.92f) + fadeIn(motion.defaultEffectsSpec())) togetherWith
                        (scaleOut(motion.defaultSpatialSpec(), targetScale = 0.96f) + fadeOut(motion.fastEffectsSpec()))
                else ->
                    (scaleIn(motion.defaultSpatialSpec(), initialScale = 0.96f) + fadeIn(motion.defaultEffectsSpec())) togetherWith
                        (scaleOut(motion.defaultSpatialSpec(), targetScale = 0.92f) + fadeOut(motion.fastEffectsSpec()))
            }.apply {
                // Quem está mais fundo na pilha fica por cima ao entrar; ao sair, a tela que sai fica por cima
                targetContentZIndex = if (avancando && de !is Screen.Edit) 1f else -1f
            }
        },
        contentKey = { it.last() },
        label = "tela",
    ) { stack ->
        when (val screen = stack.last()) {
            Screen.Home -> HomeScreen(
                waters = vm.waters
                    .map { it to vm.evaluation(it) }
                    .sortedByDescending { it.second.score ?: -1 },
                loaded = vm.loaded,
                onOpen = vm::open,
                onCamera = openCamera,
                onGallery = openGallery,
                onManual = vm::startManual,
            )

            Screen.Edit -> vm.draft?.let { d ->
                EditScreen(
                    draft = d,
                    onBack = vm::back,
                    onSave = vm::save,
                    onCamera = openCamera,
                    onGallery = openGallery,
                    onRemovePhoto = vm::removePhoto,
                )
            }

            is Screen.Result -> vm.water(screen.id)?.let { w ->
                ResultScreen(
                    water = w,
                    eval = vm.evaluation(w),
                    all = vm.waters,
                    onBack = vm::back,
                    onEdit = { vm.edit(w.id) },
                    onDelete = { vm.delete(w.id) },
                    onOpen = vm::open,
                )
            }
        }
    }
}
